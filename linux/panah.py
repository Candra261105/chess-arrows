from pathlib import Path
import math
import subprocess
import threading
import time
import gi
gi.require_version('Gtk', '3.0')
gi.require_version('GdkX11', '3.0')
gi.require_version('Wnck', '3.0')
from gi.repository import Gtk, GdkX11, GLib, Wnck
import cairo
import chess
import chess.engine
import cv2
import numpy as np
from chess_assistant.vision import board_detect, position
from chess_assistant.vision.recognizer import Recognizer

ROOT = Path(__file__).resolve().parent
cv2.setNumThreads(1)


def advance(old, new):
    if old.board_fen() == new.board_fen():
        return old
    if old.move_stack:
        prev = old.copy()
        prev.pop()
        if prev.board_fen() == new.board_fen():
            return prev
    for move in old.legal_moves:
        candidate = old.copy(stack=False)
        candidate.push(move)
        if candidate.board_fen() == new.board_fen():
            old.push(move)
            return old
    return None


def track(boards, observed):
    if boards and boards[0].board_fen() == observed.board_fen():
        return boards
    for board in boards:
        current = advance(board, observed)
        if current is not None:
            return [current]
    # Recover the opening move, including castling and en passant metadata.
    opening = advance(chess.Board(), observed)
    if opening is not None:
        return [opening]
    candidates = []
    for color in (chess.WHITE, chess.BLACK):
        candidate = observed.copy(stack=False)
        candidate.turn = color
        if candidate.is_valid():
            candidates.append(candidate)
    return candidates


class Capture:
    def __init__(self):
        self.proc = subprocess.Popen([ROOT/'capture/target/release/panah-capture'],
                                     stdin=subprocess.PIPE, stdout=subprocess.PIPE)

    def grab(self, xid, region):
        x, y, w, h = region
        self.proc.stdin.write(f'{xid} {x} {y} {w} {h}\n'.encode())
        self.proc.stdin.flush()
        tag = self.proc.stdout.read(1)
        if tag == b'=':
            return None
        if tag != b'+':
            raise OSError('Cannot read the window. Use X11.')
        data = self.proc.stdout.read(w*h*4)
        return cv2.cvtColor(np.frombuffer(data, np.uint8).reshape(h, w, 4), cv2.COLOR_BGRA2BGR)

    def close(self):
        self.proc.stdin.close()
        self.proc.wait(timeout=2)
        self.proc.stdout.close()


def candidates(engine, board):
    rows = engine.analyse(board, chess.engine.Limit(time=.5), multipv=3)
    moves, lines = [], []
    for row in rows:
        if not row.get('pv'):
            continue
        move = row['pv'][0]
        score = row['score'].pov(board.turn)
        label = str(score) if score.is_mate() else f'{score.score()/100:+.2f}'
        moves.append(move)
        lines.append(f'{len(moves)}. {board.san(move)}  ·  {label}')
    return moves, lines


def scan(target, stop, report, orient, turn):
    cap = engine = None
    try:
        cap = Capture()
        net = Recognizer(ROOT/'models/piece_classifier.onnx')
        boards = []
        region = last_window = last_result = pending = None
        bottom = orient
        while not stop.wait(.22):
            window = target[0]
            if not window:
                last_window = None
                continue
            xid, ox, oy, width, height = window
            if last_window != window:
                last_window = window
                region = pending = None
            if region is None:
                report('Looking for an 8×8 board…')
                img = cap.grab(xid, (0, 0, width, height))
                if img is None:
                    stop.wait(.45)
                    continue
                box = board_detect.locate_board(img)
                if not box or min(box[2]-box[0], box[3]-box[1]) < 160:
                    stop.wait(.45)
                    continue
                x, y, r, b = box
                region = (x, y, r-x, b-y)
                pending = img[y:b, x:r]
            frame = cap.grab(xid, region)
            if frame is not None:
                report('Checking position…')
                pending = frame
                continue
            if pending is None:
                continue
            grid, confidence = net.classify_squares(pending)
            pending = None
            facing = bottom if bottom is not None else position.infer_white_at_bottom(grid)
            try:
                observed = position.grid_to_board(grid, facing, chess.WHITE)
                if confidence.min() < .70:
                    raise ValueError()
            except ValueError:
                report('Show all 64 squares.')
                region = None
                stop.wait(.65)
                continue
            current = track(boards, observed)
            if len(current) > 1 and turn is not None:
                current = [b for b in current if b.turn == turn]
            if not current:
                report('Check board orientation.')
                region = None
                stop.wait(.65)
                continue
            boards, bottom = current, facing
            if len(boards) > 1:
                report('Choose the side to move or play one move.')
                continue
            if all(b.is_game_over() for b in boards):
                report('Game over · '+boards[0].result(), finish=True)
                return
            if stop.is_set() or target[0] != window:
                continue
            key = tuple(b.fen() for b in boards)
            if last_result is None or last_result[0] != key:
                report('Analyzing…')
                if engine is None:
                    engine = chess.engine.SimpleEngine.popen_uci(str(ROOT/'stockfish19'), timeout=5)
                    engine.configure({'Threads': 1, 'Hash': 16})
                moves, lines = candidates(engine, boards[0])
                lines.insert(0, 'White' if boards[0].turn else 'Black')
                last_result = key, moves, '\n'.join(lines)
            _, moves, message = last_result
            frame = cap.grab(xid, region)
            if frame is not None or target[0] != window:
                pending = frame
                continue
            report(message, (window, region, moves, facing))
    except Exception as error:
        report('Error: '+str(error)[:100], finish=True)
    finally:
        if cap:
            cap.close()
        if engine:
            engine.close()


class Arrow(Gtk.Window):
    def __init__(self):
        super().__init__(type=Gtk.WindowType.POPUP)
        self.set_visual(self.get_screen().get_rgba_visual())
        self.set_app_paintable(True)
        self.set_accept_focus(False)
        self.set_keep_above(True)
        self.connect_after('map', self.passthrough)
        self.connect_after('size-allocate', self.passthrough)
        self.connect('draw', self.draw_arrow)

    def passthrough(self, *_):
        if not self.get_realized():
            return
        self.get_window().set_pass_through(True)
        self.input_shape_combine_region(cairo.Region())
        self.get_window().input_shape_combine_region(cairo.Region(), 0, 0)
        self.get_display().sync()

    def mark(self, window, region, moves, facing):
        x, y, w, h = region
        def center(s):
            f, r = chess.square_file(s), chess.square_rank(s)
            return ((f+.5 if facing else 7.5-f)*w/8, (7.5-r if facing else r+.5)*h/8)
        self.points = [(center(m.from_square), center(m.to_square), min(w,h)/8)
                       for m in moves]
        self.move(window[1]+x, window[2]+y)
        self.resize(w,h)
        self.show_all()
        GLib.idle_add(self.passthrough)
        self.queue_draw()

    def draw_arrow(self, _, cr):
        cr.set_operator(cairo.OPERATOR_CLEAR)
        cr.paint()
        cr.set_operator(cairo.OPERATOR_OVER)
        for index, (start, end, size) in reversed(list(enumerate(self.points))):
            cr.save()
            self.draw_move(cr, start, end, size, index)
            cr.restore()
        return True

    def draw_move(self, cr, start, end, s, index):
        # Cairo keeps the previous label's current point across save/restore.
        cr.new_path()
        (x,y),(u,v) = start,end
        cr.translate(x,y)
        cr.rotate(math.atan2(v-y,u-x))
        d = math.hypot(u-x,v-y)
        for a,b in [(0,-.072*s),(d-.36*s,-.072*s),(d-.36*s,-.2*s),
                    (d,0),(d-.36*s,.2*s),(d-.36*s,.072*s),(0,.072*s)]:
            cr.line_to(a,b)
        cr.close_path()
        color = [(.68,.95,.48),(.43,.84,1),(1,.71,.45)][index]
        cr.set_source_rgb(*color)
        cr.fill_preserve()
        cr.set_line_width(max(1.5,s*.035))
        cr.set_source_rgba(.02,.15,.08,.97)
        cr.stroke()
        cr.translate(d*.48,0)
        cr.rotate(-math.atan2(v-y,u-x))
        cr.arc(0,0,s*.17,0,2*math.pi)
        cr.set_source_rgb(*color)
        cr.fill_preserve()
        cr.set_source_rgb(.05,.09,.1)
        cr.stroke()
        cr.set_font_size(.24*s)
        cr.move_to(-.075*s,.085*s)
        cr.show_text(str(index+1))


class Panel(Gtk.Window):
    def __init__(self):
        super().__init__(title='Chess Arrows')
        self.set_keep_above(True)
        self.set_resizable(False)
        self.set_border_width(10)
        self.move(12,70)
        self.screen_x = Wnck.Screen.get_default()
        self.screen_x.force_update()
        self.arrow = Arrow()
        self.stop = None
        self.worker = None
        self.target = [None]
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        self.add(box)
        box.add(Gtk.Label(label='Practice  ·  Stockfish  ·  0.5 s'))
        self.other_apps = Gtk.CheckButton.new_with_label('Include other X11 windows')
        self.other_apps.connect('toggled', self.reload)
        box.add(self.other_apps)
        self.windows = Gtk.ComboBoxText()
        self.reload()
        row = Gtk.Box(spacing=4)
        row.pack_start(self.windows,True,True,0)
        row.add(Gtk.Button.new_with_label('↻'))
        row.get_children()[1].connect('clicked', self.reload)
        box.add(row)
        self.orientation = Gtk.ComboBoxText()
        for label in ['Orientation: auto','White at bottom','Black at bottom']:
            self.orientation.append_text(label)
        self.orientation.set_active(0)
        box.add(self.orientation)
        self.orientation.connect('changed', self.pause)
        self.turn = Gtk.ComboBoxText()
        for label in ['Turn: auto', 'If unknown: White', 'If unknown: Black']:
            self.turn.append_text(label)
        self.turn.set_active(0)
        box.add(self.turn)
        self.turn.connect('changed', self.pause)
        self.windows.connect('changed',self.pause)
        self.status = Gtk.Label(label='Open a practice board.')
        self.status.set_line_wrap(True)
        self.status.set_max_width_chars(28)
        box.add(self.status)
        row = Gtk.Box(spacing=5)
        box.add(row)
        for text,callback in [('Start',self.start),('Pause',self.pause),('Close',lambda *_:self.destroy())]:
            button = Gtk.Button.new_with_label(text)
            button.connect('clicked',callback)
            row.pack_start(button,True,True,0)
        self.connect('destroy',self.exit_app)
        GLib.timeout_add(150,self.refresh)

    def reload(self,*_):
        self.windows.remove_all()
        self.available = []
        for w in reversed(self.screen_x.get_windows_stacked()):
            cls = w.get_class_group_name() or ''
            if w.is_skip_tasklist() or w.get_window_type() != Wnck.WindowType.NORMAL:
                continue
            if self.get_realized() and w.get_xid() == self.get_window().get_xid():
                continue
            if self.other_apps.get_active() or any(b in cls.lower() for b in
                    ('opera','firefox','chrom','brave','vivaldi','edge')):
                self.available.append(w)
                self.windows.append_text(f'{len(self.available)} · {cls[:18] or "Window"}')
        # Require an explicit choice when unrelated windows are listed.
        self.windows.set_active(-1 if self.other_apps.get_active() else 0)

    def refresh(self):
        if self.stop is None:
            return True
        w = self.selected
        active = self.screen_x.get_active_window()
        if w not in self.screen_x.get_windows() or w.is_minimized() or not active or (
                active != w and active.get_xid() != self.get_window().get_xid()):
            self.target[0] = None
            self.arrow.hide()
            self.status.set_text('Focus the selected window.')
        else:
            geometry = (w.get_xid(), *w.get_client_window_geometry())
            if self.target[0] != geometry:
                self.arrow.hide()
                self.target[0] = geometry
        return True

    def start(self,*_):
        self.pause()
        if self.worker and self.worker.is_alive():
            self.status.set_text('Wait, then press Start.')
            return
        index = self.windows.get_active()
        if index < 0:
            self.status.set_text('Choose a practice window.')
            return
        self.selected = self.available[index]
        if self.selected not in self.screen_x.get_windows():
            self.status.set_text('Press ↻ to refresh the list.')
            return
        self.selected.activate(Gtk.get_current_event_time() or GdkX11.x11_get_server_time(self.get_window()))
        self.stop = token = threading.Event()
        self.target = [None]
        self.refresh()
        def display(msg, data, finish):
            if self.stop is not token:
                return
            if finish:
                self.pause()
            if data and data[0] == self.target[0]:
                self.arrow.mark(*data)
            else:
                self.arrow.hide()
            self.status.set_text(msg)
        def report(msg, data=None, finish=False):
            GLib.idle_add(display,msg,data,finish)
        self.worker = threading.Thread(target=scan,args=(self.target, token, report,
                         [None,True,False][self.orientation.get_active()],
                         [None,True,False][self.turn.get_active()]))
        self.worker.start()

    def pause(self,*_):
        if self.stop:
            self.stop.set()
            self.stop = None
            self.arrow.hide()
            self.status.set_text('Paused · press Start.')

    def exit_app(self,*_):
        self.pause()
        self.arrow.destroy()
        Gtk.main_quit()


if __name__ == '__main__':
    panel = Panel()
    panel.show_all()
    Gtk.main()
