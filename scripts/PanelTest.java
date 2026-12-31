package org.chessarrows;

public class PanelTest {
    public static void main(String[] args) {
        for (int i = 0; i < 8; i++) {
            boolean bottom = (i & 1) != 0, turn = (i & 2) != 0, auto = (i & 4) != 0;
            PanelState p = new PanelState(bottom, turn, auto);
            assert p.flipped == bottom && p.black == turn;
            assert p.attempts == (auto ? 10 : 0);
            assert !p.changeTurn(true, false) && p.black == turn;
            assert !p.changeTurn(false, true) && p.black == turn;
            assert p.changeTurn(false, false) && p.black != turn;
            assert p.attempts == 0 && p.flipped == bottom;
            assert p.label().equals(turn ? "Turn: White" : "Turn: Black");
        }
        System.out.println("8 initial settings, busy, framing and turn changes passed");
    }
}
