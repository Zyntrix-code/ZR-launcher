// Dependency-free renderer for the launcher symbol. Shared by the running app
// and build.rs so the window, tray and executable use the same mark.

/// Rasterize the standalone moon-and-star mark on a transparent canvas.
pub fn app_icon_rgba(size: u32) -> Vec<u8> {
    const SAMPLES: u32 = 4;
    let mut out = Vec::with_capacity((size * size * 4) as usize);
    for y in 0..size {
        for x in 0..size {
            let mut premultiplied = [0.0f32; 3];
            let mut alpha = 0.0f32;
            for sy in 0..SAMPLES {
                for sx in 0..SAMPLES {
                    let u = (x as f32 + (sx as f32 + 0.5) / SAMPLES as f32) / size as f32;
                    let v = (y as f32 + (sy as f32 + 0.5) / SAMPLES as f32) / size as f32;
                    let pixel = sample(u, v);
                    let coverage = pixel[3] / 255.0 / (SAMPLES * SAMPLES) as f32;
                    alpha += coverage;
                    for c in 0..3 {
                        premultiplied[c] += pixel[c] * coverage;
                    }
                }
            }
            if alpha > 0.0 {
                out.extend(premultiplied.map(|v| (v / alpha).round().clamp(0.0, 255.0) as u8));
            } else {
                out.extend([0, 0, 0]);
            }
            out.push((alpha * 255.0).round().clamp(0.0, 255.0) as u8);
        }
    }
    out
}

fn sample(x: f32, y: f32) -> [f32; 4] {
    if let Some(mark) = logo_color(x, y) {
        return [mark[0], mark[1], mark[2], 255.0];
    }
    [0.0, 0.0, 0.0, 0.0]
}

/// The original crescent-and-star launcher mark, on a transparent canvas.
fn logo_color(x: f32, y: f32) -> Option<[f32; 3]> {
    let crescent_center = (x - 0.43).powi(2) + (y - 0.53).powi(2);
    let crescent_cut = (x - 0.57).powi(2) + (y - 0.43).powi(2);
    let crescent = crescent_center <= 0.32f32.powi(2) && crescent_cut >= 0.285f32.powi(2);
    let star = polygon(
        x,
        y,
        &[
            (0.50, 0.33),
            (0.545, 0.455),
            (0.67, 0.50),
            (0.545, 0.545),
            (0.50, 0.67),
            (0.455, 0.545),
            (0.33, 0.50),
            (0.455, 0.455),
        ],
    );
    let satellite = (x - 0.73).powi(2) + (y - 0.255).powi(2) <= 0.035f32.powi(2);
    let small_star = (x - 0.76).abs() + (y - 0.72).abs() <= 0.035;

    if star {
        Some(mix([184.0, 250.0, 255.0], [142.0, 180.0, 255.0], x))
    } else if crescent || satellite || small_star {
        let shade = ((x - 0.14) / 0.68).clamp(0.0, 1.0);
        Some(mix([71.0, 220.0, 255.0], [115.0, 133.0, 255.0], shade))
    } else {
        None
    }
}

fn polygon(x: f32, y: f32, points: &[(f32, f32)]) -> bool {
    let mut inside = false;
    let mut previous = points.len() - 1;
    for current in 0..points.len() {
        let (ax, ay) = points[current];
        let (bx, by) = points[previous];
        if (ay > y) != (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax {
            inside = !inside;
        }
        previous = current;
    }
    inside
}

fn mix(a: [f32; 3], b: [f32; 3], t: f32) -> [f32; 3] {
    [
        a[0] + (b[0] - a[0]) * t,
        a[1] + (b[1] - a[1]) * t,
        a[2] + (b[2] - a[2]) * t,
    ]
}

/// Windows .ico with the encoded frames at the given sizes.
#[allow(dead_code)]
pub fn ico_bytes(sizes: &[u32], mut encode: impl FnMut(u32) -> Vec<u8>) -> Vec<u8> {
    let images: Vec<Vec<u8>> = sizes.iter().copied().map(&mut encode).collect();
    let mut out = Vec::new();
    out.extend_from_slice(&[0, 0, 1, 0]);
    out.extend_from_slice(&(sizes.len() as u16).to_le_bytes());
    let mut offset = 6 + 16 * sizes.len() as u32;
    for (&size, image) in sizes.iter().zip(&images) {
        let dim = if size >= 256 { 0 } else { size as u8 };
        out.extend_from_slice(&[dim, dim, 0, 0, 1, 0, 32, 0]);
        out.extend_from_slice(&(image.len() as u32).to_le_bytes());
        out.extend_from_slice(&offset.to_le_bytes());
        offset += image.len() as u32;
    }
    for image in images {
        out.extend_from_slice(&image);
    }
    out
}

/// BITMAPINFOHEADER + bottom-up BGRA pixels + (empty) AND mask.
#[allow(dead_code)]
pub fn bmp_entry(size: u32) -> Vec<u8> {
    let rgba = app_icon_rgba(size);
    let mask_row = size.div_ceil(32) * 4;
    let mut out = Vec::new();
    out.extend_from_slice(&40u32.to_le_bytes());
    out.extend_from_slice(&(size as i32).to_le_bytes());
    out.extend_from_slice(&(size as i32 * 2).to_le_bytes());
    out.extend_from_slice(&1u16.to_le_bytes());
    out.extend_from_slice(&32u16.to_le_bytes());
    out.extend_from_slice(&[0u8; 24]);
    for y in (0..size).rev() {
        for x in 0..size {
            let i = ((y * size + x) * 4) as usize;
            out.extend_from_slice(&[rgba[i + 2], rgba[i + 1], rgba[i], rgba[i + 3]]);
        }
    }
    out.extend(std::iter::repeat_n(0u8, (mask_row * size) as usize));
    out
}
