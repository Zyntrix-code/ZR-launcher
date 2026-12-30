//! Moon and space marks used as instance icons.

use std::f32::consts::{PI, TAU};

use eframe::egui::{Color32, Painter, Pos2, Shape, Stroke, Vec2};
use zr_core::instances::{FlakeStyle, InstanceIcon};

/// Color of an instance icon: custom or the theme accent.
pub fn icon_color(icon: &InstanceIcon, accent: Color32) -> Color32 {
    icon.color
        .map_or(accent, |[r, g, b]| Color32::from_rgb(r, g, b))
}

/// Draw `style` centred at `center`.
pub fn draw(
    painter: &Painter,
    style: FlakeStyle,
    center: Pos2,
    radius: f32,
    rotation: f32,
    color: Color32,
) {
    let stroke = Stroke::new((radius * 0.075).max(1.15), color);
    let thin = Stroke::new(stroke.width * 0.78, color);
    let line = |a: Pos2, b: Pos2, s: Stroke| painter.line_segment([a, b], s);
    match style {
        FlakeStyle::Classic => {
            let outer: Vec<Pos2> = (0..=36)
                .map(|i| {
                    let a = -0.92 - i as f32 / 36.0 * (TAU - 1.84) + rotation;
                    center + Vec2::angled(a) * radius * 0.78
                })
                .collect();
            let inner: Vec<Pos2> = (0..=30)
                .rev()
                .map(|i| {
                    let a = -0.92 - i as f32 / 30.0 * (TAU - 1.84) + rotation;
                    center + Vec2::new(radius * 0.26, 0.0) + Vec2::angled(a) * radius * 0.55
                })
                .collect();
            let mut crescent = outer;
            crescent.extend(inner);
            painter.add(Shape::closed_line(crescent, stroke));
        }
        FlakeStyle::Stellar => {
            painter.add(Shape::circle_stroke(center, radius * 0.39, stroke));
            painter.add(Shape::line(
                ellipse(center, radius * 0.92, radius * 0.35, -0.48 + rotation),
                stroke,
            ));
            painter.circle_filled(
                center + Vec2::angled(-0.48 + rotation) * radius * 0.92,
                radius * 0.09,
                color,
            );
        }
        FlakeStyle::Dendrite => {
            let head = center + Vec2::new(radius * 0.28, -radius * 0.06);
            painter.circle_stroke(head, radius * 0.24, stroke);
            for offset in [-0.28, 0.0, 0.28] {
                line(
                    center + Vec2::new(-radius * 0.82, radius * offset - radius * 0.06),
                    center + Vec2::new(-radius * 0.02, radius * offset - radius * 0.06),
                    thin,
                );
            }
        }
        FlakeStyle::Plate => {
            painter.add(Shape::circle_stroke(center, radius * 0.78, stroke));
            let terminator: Vec<Pos2> = (0..=24)
                .map(|i| {
                    let y = -0.66 + i as f32 / 24.0 * 1.32;
                    center + Vec2::new(
                        radius * (0.16 + 0.36 * (1.0 - (y / 0.66).powi(2))),
                        radius * y,
                    )
                })
                .collect();
            painter.add(Shape::line(terminator, thin));
            for (x, y, r) in [(-0.30, -0.18, 0.10), (-0.32, 0.28, 0.08), (0.35, 0.26, 0.07)] {
                painter.circle_stroke(center + Vec2::new(radius * x, radius * y), radius * r, thin);
            }
        }
        FlakeStyle::Star => {
            let points: Vec<Pos2> = (0..8)
                .map(|i| {
                    let r = if i % 2 == 0 { radius * 0.78 } else { radius * 0.22 };
                    center + Vec2::angled(rotation + i as f32 * PI / 4.0 - PI / 2.0) * r
                })
                .collect();
            painter.add(Shape::closed_line(points, stroke));
            painter.circle_filled(center + Vec2::new(radius * 0.82, -radius * 0.35), radius * 0.08, color);
        }
        FlakeStyle::Crystal => {
            painter.add(Shape::circle_stroke(center, radius * 0.38, stroke));
            painter.add(Shape::line(
                ellipse(center, radius * 0.88, radius * 0.29, 0.46 + rotation),
                stroke,
            ));
            line(
                center + Vec2::angled(rotation - PI / 2.0) * radius * 0.38,
                center + Vec2::angled(rotation - PI / 2.0) * radius * 0.88,
                thin,
            );
            painter.circle_filled(center, radius * 0.09, color);
        }
    }
}

fn ellipse(center: Pos2, rx: f32, ry: f32, angle: f32) -> Vec<Pos2> {
    let (sin, cos) = angle.sin_cos();
    (0..=60)
        .map(|i| {
            let t = i as f32 / 60.0 * TAU;
            let x = rx * t.cos();
            let y = ry * t.sin();
            center + Vec2::new(x * cos - y * sin, x * sin + y * cos)
        })
        .collect()
}

/// Preset colors offered in the instance icon picker.
pub const SWATCHES: [[u8; 3]; 8] = [
    [0x7d, 0xd3, 0xfc], // ice
    [0x34, 0xd3, 0x99], // aurora green
    [0xa7, 0x8b, 0xfa], // violet
    [0xf4, 0x72, 0xb6], // rose
    [0xfb, 0xbf, 0x24], // amber
    [0x5e, 0xea, 0xd4], // mint
    [0xf8, 0x71, 0x71], // coral
    [0xe6, 0xf1, 0xff], // frost white
];
