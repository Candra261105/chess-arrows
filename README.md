# Chess Arrows

**[Open the analysis board](https://candra261105.github.io/chess-arrows/)** · [Linux overlay](#linux-training-overlay) · [Build from source](#build-from-source)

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

## Where it runs

| Version | Requirements | Analysis |
| --- | --- | --- |
| [Browser](https://candra261105.github.io/chess-arrows/) | A modern browser with WebAssembly and Web Workers on Android, iPhone, iPad, Linux, macOS or Windows | Rust engine on the device |
| Linux training overlay | Composited X11 desktop, compatible browser and local dependencies below | Stockfish MultiPV |
| Command line | Rust toolchain | Same search as the browser, JSON output |

The web app uses its own board. It does not request screen access or send positions to an analysis server. The static site is hosted by GitHub Pages. Mobile and desktop layouts were exercised in Chromium on Linux at widths of 320, 390, 768, 820, 1024 and 1440 pixels. Physical iOS, Android, Windows and Mac devices still need testing.

### How the web engine works

Rust handles FEN parsing, legal moves, move notation and ranking. It searches three plies with alpha-beta pruning and extends tactical leaves up to two more plies. Material, square placement and pawn advancement contribute to evaluation. A Web Worker runs the compiled engine so the page can keep responding during analysis.

The search is intentionally shallow and can overlook tactics. It does not track repetition or adjudicate move-count draws. For deeper study, compare with Stockfish. Use these tools for solo practice and post-game review. Respect the fair-play rules of your chess platform.

## Build from source

The checked-in `docs/` directory includes a working WebAssembly build. To serve it locally, run `python3 -m http.server 8080 --bind 127.0.0.1 --directory docs` and visit `http://127.0.0.1:8080/`.

To rebuild on Linux or macOS with current stable Rust:

```sh
git clone https://github.com/Candra261105/chess-arrows.git
cd chess-arrows
rustup target add wasm32-unknown-unknown
sh scripts/build.sh
cargo test --workspace --release --locked
cargo run --release -p panah-cli -- '7k/5Q2/6K1/8/8/8/8/8 w - - 0 1'
```

GitHub Pages serves `main:/docs`. Rebuild and commit `docs/chess.wasm` whenever the Rust engine changes.

For browser tests, install Playwright locally (`npm install --no-save --package-lock=false playwright` and `npx playwright install chromium`). With the local server running, execute `node scripts/browser.cjs http://127.0.0.1:8080/`. Running without a URL uses port 8736 and refreshes the screenshots.

## Linux training overlay

The optional desktop tool captures the selected browser window through Rust and X11 Composite. Python, GTK and OpenCV recognize the board and draw click-through arrows. Frames are processed locally. Only start capture on a window you want analyzed.

On Debian-based desktops, the system packages include `python3-venv`, `python3-gi`, `python3-gi-cairo`, `gir1.2-gtk-3.0`, `gir1.2-wnck-3.0` and `stockfish`. With those installed, run from the repository root:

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
- [Stockfish](https://stockfishchess.org/) is a separate GPL engine. The executable, vision model and opening books are not bundled here.
