use serde_json::{json, Value};
use shakmaty::{
    fen::Fen, san::SanPlus, uci::UciMove, CastlingMode, Chess, Color, EnPassantMode, Move,
    Position, Role,
};

fn evaluate(p: &Chess) -> i32 {
    let mut score = 0;
    for (sq, piece) in p.board() {
        let x = sq.file() as i32;
        let y = sq.rank() as i32;
        let advance = if piece.color == Color::White {
            y
        } else {
            7 - y
        };
        let center = 14 - (2 * x - 7).abs() - (2 * y - 7).abs();
        let value = match piece.role {
            Role::Pawn => {
                let central = (3..=4).contains(&x) && (3..=4).contains(&y);
                100 + advance * 4 + center * 2 + if central { 18 } else { 0 }
            }
            Role::Knight => 300 + center * 5,
            Role::Bishop => 325 + center * 2,
            Role::Rook => 500 + advance * 2,
            Role::Queen => 900 + center,
            Role::King => -center * 2,
        };
        score += if piece.color == p.turn() {
            value
        } else {
            -value
        };
    }
    score
}

const MATE: i32 = 30000;
fn search(p: &Chess, depth: u8, ply: i32, mut alpha: i32, beta: i32) -> i32 {
    let mut moves = p.legal_moves();
    if moves.is_empty() {
        return if p.is_check() { ply - MATE } else { 0 };
    }
    if p.is_insufficient_material() {
        return 0;
    }
    // Extend tactical leaves by up to two plies.
    if depth == 0 {
        if ply >= 5 {
            return evaluate(p);
        }
        if !p.is_check() {
            alpha = alpha.max(evaluate(p));
            if alpha >= beta {
                return alpha;
            }
            moves.retain(|m| m.is_capture() || m.is_promotion());
        }
    }
    moves.sort_unstable_by_key(|m| (!m.is_promotion(), !m.is_capture()));
    for m in moves {
        let mut child = p.clone();
        child.play_unchecked(m);
        alpha = alpha.max(-search(
            &child,
            depth.saturating_sub(1),
            ply + 1,
            -beta,
            -alpha,
        ));
        if alpha >= beta {
            break;
        }
    }
    alpha
}

fn analyse(fen: &str, action: &str) -> Result<Value, &'static str> {
    let (action, full) = match action.strip_suffix("\npractice") {
        Some(m) => (m, true),
        None => (action, false),
    };
    let mut p: Chess = fen
        .parse::<Fen>()
        .map_err(|_| "Invalid FEN syntax.")?
        .into_position(CastlingMode::Standard)
        .map_err(|_| "Illegal chess position.")?;
    if !action.is_empty() {
        let m = action
            .parse::<UciMove>()
            .ok()
            .and_then(|u| u.to_move(&p).ok())
            .filter(|m| p.is_legal(*m))
            .ok_or("Illegal move.")?;
        p.play_unchecked(m);
    }
    let legal = p.legal_moves();
    let state = if legal.is_empty() {
        if p.is_check() {
            "Checkmate"
        } else {
            "Stalemate"
        }
    } else if p.is_insufficient_material() {
        "Insufficient material"
    } else {
        ""
    };
    let uci = |m: Move| UciMove::from_standard(m).to_string();
    let mut ranked = Vec::new();
    if state.is_empty() {
        for &m in &legal {
            let mut q = p.clone();
            q.play_unchecked(m);
            ranked.push((-search(&q, 2, 1, -MATE, MATE), m));
        }
    }
    ranked.sort_by_key(|&(s, _)| -s);
    let moves = ranked
        .iter()
        .take(if full { ranked.len() } else { 3 })
        .map(|&(score, m)| {
            json!({
                "uci": uci(m), "san": SanPlus::from_move(p.clone(),m).to_string(), "score": score
            })
        })
        .collect::<Vec<_>>();
    let mut result = json!({
        "fen": Fen::from_position(&p,EnPassantMode::Legal).to_string(),
        "state": state, "check": p.is_check(),
        "legal": legal.into_iter().map(uci).collect::<Vec<_>>(),
        "top": &moves[..moves.len().min(3)]
    });
    if full {
        result["moves"] = Value::Array(moves);
    }
    Ok(result)
}
pub fn run(request: &str) -> String {
    let (fen, m) = request.split_once('\n').unwrap_or((request, ""));
    analyse(fen, m)
        .unwrap_or_else(|e| json!({"error":e}))
        .to_string()
}
#[cfg(test)]
mod tests {
    use super::*;
    const START: &str = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    #[test]
    fn practice_candidates() {
        let normal = analyse(START, "").unwrap();
        let full = analyse(START, "\npractice").unwrap();
        assert!(normal.get("moves").is_none());
        assert_eq!(full["top"], normal["top"]);
        assert_eq!(full["moves"].as_array().unwrap().len(), 20);
        assert_eq!(
            analyse("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1", "f7g7\npractice").unwrap()["moves"],
            json!([])
        );
    }
    #[test]
    fn opening() {
        let a = analyse(START, "").unwrap();
        let top = a["top"].as_array().unwrap();
        assert_eq!(top.len(), 3);
        assert!(top.windows(2).all(
            |w| w[0]["score"].as_i64() >= w[1]["score"].as_i64() && w[0]["uci"] != w[1]["uci"]
        ));
        assert_eq!(a["legal"].as_array().unwrap().len(), 20);
        assert!(analyse(START, "e2e5").is_err());
        assert!(analyse("bad", "").is_err());
    }
    #[test]
    fn mate() {
        let f = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1";
        assert_eq!(analyse(f, "").unwrap()["top"][0]["score"], 29999);
        assert_eq!(analyse(f, "f7g7").unwrap()["state"], "Checkmate");
        assert_eq!(analyse(f, "f7e6").unwrap()["state"], "Stalemate");
    }
    #[test]
    fn special_moves() {
        for (f, m) in [
            ("4k3/P7/8/8/8/8/8/4K3 w - - 0 1", "a7a8n"),
            ("4k3/8/8/8/8/8/8/4K2R w K - 0 1", "e1g1"),
            ("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2", "e5d6"),
        ] {
            assert!(analyse(f, m).is_ok())
        }
    }
}
