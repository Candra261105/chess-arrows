package org.chessarrows;

final class PanelState {
    final boolean flipped;
    boolean black;
    int attempts;

    PanelState(boolean bottomBlack, boolean turnBlack, boolean auto) {
        flipped = bottomBlack;
        black = turnBlack;
        attempts = auto ? 10 : 0;
    }

    boolean changeTurn(boolean busy, boolean framing) {
        if (busy || framing) return false;
        attempts = 0;
        black = !black;
        return true;
    }

    String label() { return black ? "Turn: Black" : "Turn: White"; }
}
