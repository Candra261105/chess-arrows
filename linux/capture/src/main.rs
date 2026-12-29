//! Read a composited X11 window without including the arrow or other windows.
use std::io::{self, BufRead, Write};
use x11rb::connection::Connection;
use x11rb::protocol::{
    composite::ConnectionExt as _,
    xproto::{ConnectionExt as _, ImageFormat},
};

type Error = Box<dyn std::error::Error>;

fn grab(c: &impl Connection, p: [u32; 5]) -> Result<Vec<u8>, Error> {
    let [win, x, y, w, h] = p;
    if w == 0 || h == 0 || u64::from(w) * u64::from(h) > 16_777_216 {
        return Err("invalid capture area".into());
    }
    let (x, y, w, h) = (
        i16::try_from(x)?,
        i16::try_from(y)?,
        u16::try_from(w)?,
        u16::try_from(h)?,
    );
    let pix = c.generate_id()?;
    c.composite_name_window_pixmap(win, pix)?.check()?;
    let cookie = c.get_image(ImageFormat::Z_PIXMAP, pix, x, y, w, h, u32::MAX)?;
    c.free_pixmap(pix)?;
    c.flush()?;
    let img = cookie.reply()?;
    if !matches!(img.depth, 24 | 32) || img.data.len() != usize::from(w) * usize::from(h) * 4 {
        return Err("unsupported X11 pixel format".into());
    }
    Ok(img.data)
}

fn changed(a: &[u8], b: &[u8]) -> bool {
    // Ignore alpha padding and tiny hover or cursor artifacts.
    if a.len() != b.len() {
        return true;
    }
    let min_pixels = (a.len() / 4 / 8000).max(1);
    a.chunks_exact(4)
        .zip(b.chunks_exact(4))
        .filter(|(p, q)| (0..3).any(|i| p[i].abs_diff(q[i]) > 22))
        .take(min_pixels)
        .count()
        >= min_pixels
}

fn main() -> Result<(), Error> {
    let (c, _) = x11rb::connect(None)?;
    c.composite_query_version(0, 4)?.reply()?;
    let mut last = None;
    let mut frame = Vec::new();
    let mut out = io::stdout().lock();
    for request in io::stdin().lock().lines() {
        let fields = request?
            .split_whitespace()
            .map(str::parse::<u32>)
            .collect::<Result<Vec<_>, _>>()?;
        let p: [u32; 5] = fields
            .try_into()
            .map_err(|_| "expected window + rectangle")?;
        match grab(&c, p) {
            Ok(img) if last == Some(p) && !changed(&img, &frame) => out.write_all(b"=")?,
            Ok(img) => {
                out.write_all(b"+")?;
                out.write_all(&img)?;
                frame = img;
                last = Some(p);
            }
            Err(_) => {
                last = None;
                out.write_all(b"!")?;
            }
        }
        out.flush()?;
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::changed;
    #[test]
    fn ignores_alpha_and_noise() {
        assert!(!changed(&[0, 0, 0, 0], &[1, 2, 3, 255]));
        assert!(changed(&[0, 0, 0, 0], &[0, 255, 0, 0]));
        assert!(changed(&[], &[0; 4]));
    }
}
