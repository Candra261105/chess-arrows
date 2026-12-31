# Chess Arrows

Play against the computer on your own board or compare three moves for the same turn. Chess Arrows runs on your device.

**[Open the web board](https://candra261105.github.io/chess-arrows/)** · [Download Android APK](https://github.com/Candra261105/chess-arrows/releases/download/v0.2.1-test/Chess-Arrows-test.apk) · [All downloads](https://github.com/Candra261105/chess-arrows/releases) · [Setup guide](GUIDE.md)

## Practice against the computer

[Open the web board](https://candra261105.github.io/chess-arrows/) and switch on **Practice**. The arrows disappear. Play **e4** and the computer replies. **Undo** takes back both moves so you can try **d4** instead.

[![Chess Arrows in Practice mode after White plays e4 and the computer replies. The outlined squares show the computer’s last move.](docs/screenshots/practice.png)](https://candra261105.github.io/chess-arrows/)

Tap **Intermediate · Balanced** to change the level or style. Switch Practice off to see a short review and bring back the arrows. [Playing as Black, offline use and settings](GUIDE.md#solo-practice)

## Linux overlay on Chess.com

[![Chess Arrows running over Chess.com Analysis in Opera on Linux. The Stockfish panel ranks e4 first, Nf3 second and d4 third.](docs/screenshots/linux-chesscom.png)](GUIDE.md#linux-training-overlay)

Choose a window in the [Linux X11 panel](GUIDE.md#linux-training-overlay) and press **Start**. OpenCV reads the board. In this Opera session, Stockfish suggested **1. e4**, **2. Nf3** and **3. d4** as alternatives for White's first move.

## Desktop extensions

| Chromium on Chess.com | Firefox on Lichess |
| :---: | :---: |
| ![Chromium extension drawing three arrows and showing the Turn control on Chess.com Analysis](docs/screenshots/chesscom.png) | ![Firefox add-on showing e4, d4 and Nc3 on the Lichess analysis board](docs/screenshots/firefox-lichess.png) |
| [Chrome, Edge & Opera ZIP](https://github.com/Candra261105/chess-arrows/releases/download/v0.2.0-test/Chess-Arrows-chromium.zip) | [Firefox ZIP](https://github.com/Candra261105/chess-arrows/releases/download/v0.2.0-test/Chess-Arrows-firefox.zip) |

[Install the extension](GUIDE.md#desktop-extensions), open [Chess.com Analysis](https://www.chess.com/analysis) or [Lichess Analysis](https://lichess.org/analysis), set **Turn** and press **Start arrows**. Change **Turn** manually after each move. Both extensions use the Rust engine, so their rankings can differ from Stockfish's.

## Android practice overlay

[Android 11+ test APK](https://github.com/Candra261105/chess-arrows/releases/tag/v0.2.1-test) · [Permissions and setup](GUIDE.md#android-practice-overlay)

**Start Auto** samples the full screen up to ten times to find a 2D board. Check **Bottom** and **Turn**, then tap **Scan** after each move. Press **Stop** before opening private content. Physical device testing is pending.

## Web board and Rust CLI

<details>
<summary><strong>Web app</strong> · See the standalone board on desktop and mobile</summary>

[Open the board](https://candra261105.github.io/chess-arrows/) on a computer, Android, iPhone or iPad. Tap **e4**, look at Black's replies, then press **Undo** and try **d4**. You can also paste a FEN position.

![Standalone web board with three candidate moves and the position editor](docs/screenshots/1440.png)

[Mobile web screenshot](docs/screenshots/390.png)

</details>

<details>
<summary><strong>Rust CLI</strong> · See the terminal output for a mate-in-one puzzle</summary>

Pass a FEN position to [`panah`](GUIDE.md#command-line). The `top` array lists three ways to give mate: `Qg7#`, `Qh7#` and `Qe8#`.

![Actual terminal output from the Rust CLI with legal moves and three mating moves in JSON](docs/screenshots/cli.png)

</details>

All site screenshots show real analysis sessions. Never use engine assistance against another player.

[Rust & WebAssembly build](GUIDE.md#build-from-source) · [Credits](GUIDE.md#credits-and-license) · [GPL-3.0-or-later](LICENSE)

Developed by [Candra261105](https://github.com/Candra261105) from Panah Catur.
