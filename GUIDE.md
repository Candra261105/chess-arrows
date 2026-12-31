# Chess Arrows user guide

[Home](README.md) · [Web board](https://candra261105.github.io/chess-arrows/) · [Android](#android-practice-overlay) · [Extensions](#desktop-extensions) · [Linux](#linux-training-overlay) · [CLI](#command-line) · [Build](#build-from-source)

Chess Arrows shows three ways to play the same turn. Follow a numbered arrow, try the move, then undo it to explore another line. The board works with a mouse, a touchscreen or a keyboard.

Developed by [Candra261105](https://github.com/Candra261105) from the original Panah Catur training tool.

![Desktop analysis board with three ranked moves and their scores](docs/screenshots/1440.png)

## Read the arrows

<img align="right" width="245" alt="Touch layout with move buttons below the board" src="docs/screenshots/390.png">

1. **Green** is the engine's first choice.
2. **Blue** is the second choice.
3. **Orange** is the third choice.

Each number matches a move in the list. All three moves belong to the same player. A position with fewer legal choices produces fewer suggestions. Promotions can share a destination.

Scores use the perspective of the player about to move. **+0.30** means an estimated advantage of three tenths of a pawn. **M1** means mate in one. A small difference between scores is a good reason to try both lines.

### Try a position

Paste this FEN into **Position**, then choose **Load position**:

```text
7k/5Q2/6K1/8/8/8/8/8 w - - 0 1
```

White has several ways to give mate. Play one, check the result and use **Undo** to try another.

- Tap the starting square and destination, drag a piece, or select a move in the list. Keyboard users can Tab to a square and press Enter.
- **Flip** rotates the view while keeping the same player on move.
- **Copy FEN** exports the current position. **Reset** restores the opening position. History lasts until you reload.

<br clear="right">

## Solo practice

Switch on **Practice** on the standalone web board. You take the side to move. To play Black, make White’s first move in analysis, then turn on Practice. **Flip** puts Black at the bottom. You can also load a FEN before you start.

Open **Intermediate · Balanced** to change your opponent. The five levels run from Beginner to Expert. At lower levels the computer is more likely to overlook a tactic or leave a piece undefended. All levels use the same short search. The labels have no Elo rating.

Balanced uses the engine scores alone. Aggressive favors checks and captures. Defensive favors castling and the highest-ranked move. Creative gives extra weight to alternative knight and bishop moves. Your browser remembers the two settings if local storage is available.

**Undo** takes back your move and the reply. **Redo** restores the same reply. **Reset** starts a fresh game as White and clears practice history. When the game ends or you switch Practice off, the review highlights the biggest gap between a played move and the engine’s first choice. The scores are estimates. In analysis, **Undo** steps back one move at a time.

For offline play, first open the board online and let it load. Reopen the same address in the same browser. If the board fails to load offline, reconnect and refresh. Private browsing or clearing site data can remove the cached files. Reloading starts a new analysis session.

Practice runs only on this board. It never plays moves on another site.

## Where it runs

| Version | Requirements | Analysis |
| --- | --- | --- |
| [Browser](https://candra261105.github.io/chess-arrows/) | A modern browser with WebAssembly and Web Workers on Android, iPhone, iPad, Linux, macOS or Windows | Rust engine on the device |
| Linux training overlay | Composited X11 desktop, compatible browser and local dependencies below | Stockfish MultiPV |
| Android test APK | Android 11+ on arm64-v8a or x86_64, permission to draw over apps and share the entire display | Automatic 2D board detection with optional manual framing, local Rust engine |
| Desktop test extensions | Chromium developer mode or temporary Firefox add-on | DOM adapters for supported analysis boards, local WebAssembly |
| Command line | Rust toolchain | Same search as the browser, JSON output |

The web app uses its own board. It does not request screen access or send positions to an analysis server. The static site is hosted by GitHub Pages. Mobile and desktop layouts were exercised in Chromium on Linux at widths of 320, 390, 768, 820, 1024 and 1440 pixels. Physical iOS, Android, Windows and Mac devices still need testing.

## Android practice overlay

Download `Chess-Arrows-test.apk` from [the Android test release](https://github.com/Candra261105/chess-arrows/releases/tag/v0.3.0-test). Verify the SHA-256 digest before installing. This is a development build with a temporary signing key. Replacing it with a different build may require uninstalling it first. Only allow installation from a trusted source and turn that permission off again afterwards.

1. Open **Chess Arrows**. If Black is at the bottom, turn on the first switch. If Black is to move, turn on the second. For example, after **1. e4** with White at the bottom, only the second color switch should be on. The app remembers these settings for the next session.
2. Leave **Find board on start** off for manual scans. Turn it on to search up to ten full-screen frames for a 2D board. The search stops when it finds the board.
3. Tap **Start practice overlay**. Allow display over other apps, return and tap Start again if prompted. Share the **entire screen**, then open your practice board.
4. Tap **Scan** to refresh the position for the side shown. After one move, tap **Turn** to switch sides and scan at once. After two moves, use **Scan**. The app cannot infer whose turn it is. Changing **Turn** only affects the current session.
5. Drag the status line to move the panel. Tap it to reveal **Clear** (hide arrows and cancel retries) or **Frame** (mark the top left and bottom right of the board, then tap **Scan**). To return to automatic framing, open **Frame** and tap **Cancel**.
6. Tap **Stop** or use Android’s screen-sharing control to finish. To change orientation, stop and start a new session with the new settings. Rotating the screen can end the session.

**Privacy:** Screen sharing stays active until you stop the session, even between scans. Each frame may contain sensitive information outside the board. The app processes images in memory and does not save screenshots. The manifest requests no network or accessibility permissions. Notifications, protected windows, overlay restrictions, device policies and custom themes can interfere. Stop sharing before switching to sensitive apps.

**Limits:** This is an experimental APK. Android hardware testing is pending. Recognition can be wrong even when a position is legal. The Android overlay cannot identify the game mode. Use it only for permitted training or completed games. See [Chess.com Fair Play](https://www.chess.com/legal/fair-play) and [Lichess Fair Play](https://lichess.org/page/fair-play). Never request engine help against another player. iPhone and iPad users can use the web board; there is no cross-app iOS overlay.

### Rebuild the APK

The manual [Android workflow](.github/workflows/android.yml) runs Rust tests, builds the JNI library for both architectures, checks the upstream model digest, builds a debug APK and verifies the Android signature. Run it via **Actions → Android practice APK → Run workflow** in your own fork. The artifact is `android-test`. Signing credentials are not stored in this repository.

## Desktop extensions

Download the corresponding ZIP from [the test release](https://github.com/Candra261105/chess-arrows/releases/tag/v0.2.0-test) and extract it.

- **Chrome, Edge, Opera:** open the extensions manager, enable developer mode, choose **Load unpacked** and select the folder containing `manifest.json`.
- **Firefox desktop:** open `about:debugging#/runtime/this-firefox`, choose **Load Temporary Add-on** and select `manifest.json`. The unsigned test add-on is removed when Firefox restarts.

Open [Chess.com Analysis](https://www.chess.com/analysis) or [Lichess Analysis](https://lichess.org/analysis), reload if necessary, choose **Turn** and press **Start arrows**. Change **Turn** manually when the player changes. Press **Stop** to clear the arrows. The extension reads piece positions on supported analysis pages, draws a click-through canvas and never plays moves. Its scripts do not run on ordinary play URLs.

On Linux, the Chromium extension displayed three arrows on the official Chess.com and Lichess analysis boards. The temporary Firefox add-on displayed three arrows on Lichess. The Opera screenshot shows the separate Linux X11 overlay. These checks cover the starting position, and site layout changes can affect recognition. Automated Chromium tests also cover turn selection, resizing, stopping and exclusion of play URLs on simulated boards.

Both the Android scanner and the extensions omit castling and en passant rights because the visible pieces alone do not establish that history. Use the web board with a complete FEN when those rights matter.

Build packages with `python3 scripts/package.py` after building the web engine. Run `node scripts/extension.cjs` with Playwright and its Chromium browser installed. Output archives and unpacked directories are created under `target/`.

## How the web engine works

Rust handles FEN parsing, legal moves, move notation and ranking. It searches three plies with alpha-beta pruning and extends tactical leaves up to two more plies. Material, square placement and pawn advancement contribute to evaluation. A Web Worker runs the compiled engine so the page can keep responding during analysis.

The search is intentionally shallow and can overlook tactics. It does not track repetition or adjudicate move-count draws. For deeper study, compare with Stockfish. Use these tools for solo practice and post-game review. Respect the fair-play rules of your chess platform.

## Command line

From the repository root, pass a quoted FEN to the Rust CLI:

```sh
cargo run --release -p panah-cli -- '7k/5Q2/6K1/8/8/8/8/8 w - - 0 1'
```

Read `top` in the JSON output. Each entry contains a move in algebraic notation (`san`), its coordinates (`uci`) and a `score`. In this puzzle, `Qg7#` is one of the ways White can finish the game.

## Build from source

The checked-in `docs/` directory includes a working WebAssembly build. To serve it locally, run `python3 -m http.server 8080 --bind 127.0.0.1 --directory docs` and visit `http://127.0.0.1:8080/`.

To rebuild on Linux or macOS with current stable Rust:

```sh
git clone https://github.com/Candra261105/chess-arrows.git
cd chess-arrows
rustup target add wasm32-unknown-unknown
sh scripts/build.sh
cargo test --workspace --release --locked
```

GitHub Pages serves `main:/docs`. Rebuild and commit `docs/chess.wasm` whenever the Rust engine changes.

For browser tests, install Playwright locally (`npm install --no-save --package-lock=false playwright` and `npx playwright install chromium`). With the local server running, execute `node scripts/browser.cjs http://127.0.0.1:8080/`. Running without a URL uses port 8736 and refreshes the screenshots.

## Linux training overlay

The optional desktop tool captures the selected window through Rust and X11 Composite. Python, GTK and OpenCV recognize the board and draw click-through arrows. Frames are processed locally. Only start capture on a window you want analyzed. For a native training app, enable **Include other X11 windows** and explicitly select the appropriate window. This can list unrelated apps too.

On Debian-based desktops, the system packages include `python3-venv`, `python3-gi`, `python3-gi-cairo`, `gir1.2-gtk-3.0`, `gir1.2-wnck-3.0` and `stockfish`. The overlay has been tested on Linux Mint. The full clean-install sequence below has not been tested on a fresh system. Run it from the repository root:

```sh
cargo test --manifest-path linux/capture/Cargo.toml --locked
cargo build --release --manifest-path linux/capture/Cargo.toml --locked
python3 -m venv --system-site-packages linux/.venv
git clone https://github.com/thomas-degroote/macOS-menubar-stockfish-chess-assistant.git linux/vision
git -C linux/vision checkout eda2432e323c73f73929050437cc1c3c0b7b998e
linux/.venv/bin/python -m pip install ./linux/vision
ln -s vision/models linux/models
ln -s /usr/games/stockfish linux/stockfish19
GDK_BACKEND=x11 GDK_SCALE=1 linux/.venv/bin/python linux/panah.py
```

Adjust the Stockfish path if necessary. Choose a browser window containing an unobstructed 2D practice board and press **Start**. If the turn is ambiguous, choose the player under **If unknown** and start again. **Pause** stops scanning. Recognition depends on the theme, scale and orientation. A single screenshot cannot establish castling rights or en passant history. The overlay requires X11; the web board also works on Wayland.

## Credits and license

- Chess Arrows is distributed under [GPL-3.0-or-later](LICENSE). The Rust rules library [shakmaty](https://github.com/niklasf/shakmaty) is GPL-3.0-or-later.
- The Linux integration builds on [Thomas De Groote's OpenCV Stockfish Chess Assistant](https://github.com/thomas-degroote/macOS-menubar-stockfish-chess-assistant) ([MIT notice](linux/UPSTREAM-LICENSE)). It also uses [python-chess](https://github.com/niklasf/python-chess), OpenCV, GTK and x11rb.
- [Stockfish](https://stockfishchess.org/) is a separate GPL engine. Its executable and opening books are not bundled here.
- The Android build embeds the [upstream piece classifier](https://github.com/thomas-degroote/macOS-menubar-stockfish-chess-assistant/tree/eda2432e323c73f73929050437cc1c3c0b7b998e/models) with its MIT notice. It runs through [Microsoft ONNX Runtime 1.21.0](https://github.com/microsoft/onnxruntime/tree/v1.21.0) ([MIT license](https://github.com/microsoft/onnxruntime/blob/v1.21.0/LICENSE)).
