# Chess Arrows

Compare up to three chess moves for the same turn. Chess Arrows ranks them on your device and draws numbered arrows on the board.

**[Open the web board](https://candra261105.github.io/chess-arrows/)** · [Download Android APK](https://github.com/Candra261105/chess-arrows/releases/download/v0.2.1-test/Chess-Arrows-test.apk) · [All downloads](https://github.com/Candra261105/chess-arrows/releases) · [Setup guide](GUIDE.md)

[![White can play the king's pawn to e4, the queen's pawn to d4, or the knight to c3. The numbered arrows show alternatives for White's first move.](docs/screenshots/opening.png)](https://candra261105.github.io/chess-arrows/)

**Try it:** Play **e4** on the [web board](https://candra261105.github.io/chess-arrows/). Notice Black's replies. Press **Undo** and try **d4** to see what changes.

<a name="android-practice-overlay"></a>
<a name="desktop-extensions"></a>
<a name="linux-training-overlay"></a>

## Choose your version

| Version | How it works |
| --- | --- |
| **[Web app](https://candra261105.github.io/chess-arrows/)** | Tap or drag a piece, or paste a FEN position. Runs in modern browsers on Android, iPhone, iPad, Windows, macOS and Linux. |
| **[Android APK](GUIDE.md#android-practice-overlay)** · 11+ | **Start Auto** looks for an 8×8 practice board on your screen. Check **Bottom** and **Turn**, then tap **Scan** after each move. |
| **[Chrome, Edge & Opera ZIP](https://github.com/Candra261105/chess-arrows/releases/download/v0.2.0-test/Chess-Arrows-chromium.zip)** | [Load the unpacked extension](GUIDE.md#desktop-extensions). On a Chess.com or Lichess analysis board, set **Turn** and press **Start arrows**. |
| **[Firefox ZIP](https://github.com/Candra261105/chess-arrows/releases/download/v0.2.0-test/Chess-Arrows-firefox.zip)** | [Load the temporary desktop add-on](GUIDE.md#desktop-extensions). It uses the same analysis controls and lasts until Firefox restarts. |
| **[Linux X11 overlay](GUIDE.md#linux-training-overlay)** | Select a training window and press **Start**. OpenCV reads the pieces and Stockfish ranks the moves. |
| **[Rust CLI](GUIDE.md#command-line)** | Pass a FEN string to `panah` and get legal moves and ranked suggestions as JSON. |

**Test builds:** Android needs full-screen sharing. Tap **Stop** before opening private content. Physical Android devices, Firefox and live site integrations still need testing.

Use Chess Arrows for solo practice or post-game review. Never use engine assistance against another player.

<a name="build-from-source"></a>

[Desktop preview](docs/screenshots/1440.png) · [Mobile web preview](docs/screenshots/390.png) · [Rust & WebAssembly build](GUIDE.md#build-from-source) · [Credits](GUIDE.md#credits-and-license) · [GPL-3.0-or-later](LICENSE)

Developed by [Candra261105](https://github.com/Candra261105) from Panah Catur.
