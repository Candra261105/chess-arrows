fn main() {
    let fen = std::env::args().nth(1).expect("Usage: panah 'FEN'");
    println!("{}", panah_core::run(&fen));
}
