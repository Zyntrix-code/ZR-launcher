//! Procedural zr backdrop: sky, stars, moon/sun, shooting stars,
//! aurora, ice mountains with mist, a pine tree line and snowfall.
//! Everything is vector-painted each frame (no image assets). Colors come
//! from the active theme's `Scene`; with `animated = false` it renders one
//! still frame.

mod snow;
mod terrain;

use std::f32::consts::TAU;

use eframe::egui::epaint::Mesh;
use eframe::egui::{Color32, Painter, Rect, Shape, Stroke, pos2, vec2};

use super::{additive, glow, hash01, lerp_color};
use crate::theme::{Celestial, Scene};

const STAR_COUNT: u32 = 90;
/// Stars live in the upper part of the sky only (fraction of height).
const STAR_BAND: f32 = 0.42;
const AURORA_STEP: f32 = 8.0;
/// Two independent streams of shooting stars, each firing once per period at
/// a random moment: together about one every three seconds, never regular.
const SHOOTING_PERIODS: [f32; 2] = [5.0, 7.0];
const SHOOTING_DURATION: f32 = 0.9;
const MOON_RADIUS: f32 = 20.0;

struct Aurora {
    color: Color32,
    /// Vertical position of the bright edge, as a fraction of the height.
    y: f32,
    /// Curtain height in px.
    height: f32,
    speed: f32,
    brightness: f32,
}

const AURORAS: [Aurora; 3] = [
    Aurora {
        color: Color32::from_rgb(0x34, 0xd3, 0x99),
        y: 0.20,
        height: 130.0,
        speed: 1.0,
        brightness: 0.42,
    },
    Aurora {
        color: Color32::from_rgb(0x22, 0xd3, 0xee),
        y: 0.27,
        height: 100.0,
        speed: 0.7,
        brightness: 0.32,
    },
    Aurora {
        color: Color32::from_rgb(0xa7, 0x8b, 0xfa),
        y: 0.16,
        height: 80.0,
        speed: 1.3,
        brightness: 0.22,
    },
];

pub fn paint(painter: &Painter, rect: Rect, scene: &Scene, time: f32, animated: bool) {
    let t = if animated { time } else { 0.0 };
    sky(painter, rect, scene);
    if scene.star_strength > 0.0 {
        stars(painter, rect, t, scene);
        if animated {
            for (stream, period) in SHOOTING_PERIODS.into_iter().enumerate() {
                shooting_star(painter, rect, t, period, stream as u32, scene);
            }
        }
    }
    celestial(painter, rect, scene);
    if scene.aurora_strength > 0.0 {
        for (i, aurora) in AURORAS.iter().enumerate() {
            aurora_ribbon(painter, rect, t, i as f32, aurora, scene.aurora_strength);
        }
    }
    terrain::paint(painter, rect, scene);
    snow::paint(painter, rect, t, scene.snow);
}

/// Deep space: a turning Milky Way, a black hole, Saturn and Earth.
pub fn space(painter: &Painter, rect: Rect, time: f32, animated: bool) {
    let t = if animated { time } else { 0.0 };
    gradient_sky(
        painter,
        rect,
        [
            Color32::from_rgb(4, 7, 24),
            Color32::from_rgb(13, 17, 52),
            Color32::from_rgb(31, 18, 66),
        ],
    );
    for i in 0..185 {
        let x = rect.left() + hash01(i, 31) * rect.width();
        let y = rect.top() + hash01(i, 32) * rect.height();
        let pulse = 0.45 + 0.55 * (t * (0.38 + hash01(i, 33)) + hash01(i, 34) * TAU).sin();
        let color = if i % 7 == 0 {
            Color32::from_rgb(171, 203, 255)
        } else {
            Color32::from_rgb(225, 235, 255)
        };
        painter.circle_filled(
            pos2(x, y),
            0.6 + hash01(i, 35) * 1.0,
            additive(color, pulse),
        );
    }

    let unit = rect.width().min(rect.height());
    let galaxy = pos2(
        rect.left() + rect.width() * 0.42,
        rect.top() + rect.height() * 0.52,
    );
    glow(
        painter,
        galaxy,
        unit * 0.39,
        Color32::from_rgb(86, 94, 255),
        0.62,
    );
    spiral_galaxy(painter, galaxy, unit, t);

    let hole = pos2(
        rect.left() + rect.width() * 0.78,
        rect.top() + rect.height() * 0.36,
    );
    let hole_r = unit * 0.073;
    glow(
        painter,
        hole,
        hole_r * 2.6,
        Color32::from_rgb(255, 115, 82),
        0.56,
    );
    orbit_path(
        painter,
        hole,
        hole_r * 1.9,
        hole_r * 0.64,
        -0.24 + t * 0.04,
        Color32::from_rgb(255, 186, 126),
        4.0,
    );
    orbit_path(
        painter,
        hole,
        hole_r * 2.15,
        hole_r * 0.76,
        -0.24 + t * 0.04,
        Color32::from_rgb(146, 178, 255),
        1.5,
    );
    painter.circle_filled(hole, hole_r * 1.04, Color32::from_rgb(1, 2, 8));
    painter.circle_stroke(
        hole,
        hole_r * 1.03,
        Stroke::new(1.5, Color32::from_rgb(26, 20, 50)),
    );

    let saturn_pos = pos2(
        rect.left() + rect.width() * 0.16,
        rect.top() + rect.height() * 0.28,
    );
    saturn(painter, saturn_pos, unit * 0.053, t);
    let earth_pos = pos2(
        rect.left() + rect.width() * 0.80,
        rect.top() + rect.height() * 0.76,
    );
    earth(painter, earth_pos, unit * 0.072, t);
}

fn spiral_galaxy(painter: &Painter, center: eframe::egui::Pos2, unit: f32, time: f32) {
    let core = unit * 0.027;
    glow(
        painter,
        center,
        unit * 0.14,
        Color32::from_rgb(157, 143, 255),
        0.82,
    );
    painter.circle_filled(center, core * 1.5, Color32::from_rgb(255, 219, 188));
    painter.circle_filled(center, core * 0.78, Color32::WHITE);

    for arm in 0..3 {
        let mut points = Vec::with_capacity(90);
        for step in 0..90 {
            let theta = step as f32 / 89.0 * 5.6;
            let radius = unit * (0.018 + theta * 0.031);
            let angle = theta * 1.18 + arm as f32 * TAU / 3.0 + time * 0.018;
            points.push(center + vec2(angle.cos() * radius * 1.65, angle.sin() * radius * 0.78));
        }
        let color = match arm {
            0 => Color32::from_rgba_unmultiplied(117, 190, 255, 160),
            1 => Color32::from_rgba_unmultiplied(203, 142, 255, 138),
            _ => Color32::from_rgba_unmultiplied(110, 231, 244, 132),
        };
        painter.add(Shape::line(points, Stroke::new(unit * 0.012, color)));
    }
    for i in 0..55 {
        let theta = hash01(i, 80) * TAU;
        let radius = unit * (0.08 + hash01(i, 81) * 0.19);
        let point = center + vec2(theta.cos() * radius * 1.65, theta.sin() * radius * 0.78);
        let size = 0.6 + hash01(i, 82) * 1.1;
        painter.circle_filled(
            point,
            size,
            additive(Color32::from_rgb(205, 222, 255), 0.5 + hash01(i, 83) * 0.45),
        );
    }
}

fn orbit_path(
    painter: &Painter,
    center: eframe::egui::Pos2,
    rx: f32,
    ry: f32,
    rotation: f32,
    color: Color32,
    width: f32,
) {
    let (sin, cos) = rotation.sin_cos();
    let points = (0..=96)
        .map(|i| {
            let angle = i as f32 / 96.0 * TAU;
            let x = rx * angle.cos();
            let y = ry * angle.sin();
            center + vec2(x * cos - y * sin, x * sin + y * cos)
        })
        .collect();
    painter.add(Shape::line(points, Stroke::new(width, color)));
}

fn saturn(painter: &Painter, center: eframe::egui::Pos2, radius: f32, time: f32) {
    glow(
        painter,
        center,
        radius * 2.2,
        Color32::from_rgb(255, 190, 118),
        0.28,
    );
    orbit_path(
        painter,
        center,
        radius * 2.0,
        radius * 0.62,
        -0.36 + time * 0.025,
        Color32::from_rgb(225, 190, 145),
        radius * 0.20,
    );
    painter.circle_filled(center, radius, Color32::from_rgb(207, 156, 105));
    painter.circle_filled(
        center - vec2(radius * 0.22, radius * 0.24),
        radius * 0.70,
        Color32::from_rgb(246, 205, 146),
    );
    painter.circle_filled(
        center + vec2(radius * 0.24, radius * 0.30),
        radius * 0.70,
        Color32::from_rgb(156, 107, 79),
    );
    orbit_path(
        painter,
        center,
        radius * 2.0,
        radius * 0.62,
        -0.36 + time * 0.025,
        Color32::from_rgba_unmultiplied(245, 215, 173, 200),
        1.3,
    );
}

fn earth(painter: &Painter, center: eframe::egui::Pos2, radius: f32, time: f32) {
    glow(
        painter,
        center,
        radius * 2.5,
        Color32::from_rgb(74, 174, 255),
        0.36,
    );
    painter.circle_filled(center, radius, Color32::from_rgb(22, 94, 184));
    painter.circle_filled(
        center - vec2(radius * 0.20, radius * 0.24),
        radius * 0.78,
        Color32::from_rgb(45, 151, 224),
    );
    painter.add(Shape::convex_polygon(
        vec![
            center + vec2(-radius * 0.63, -radius * 0.18),
            center + vec2(-radius * 0.33, -radius * 0.56),
            center + vec2(-radius * 0.02, -radius * 0.48),
            center + vec2(radius * 0.07, -radius * 0.16),
            center + vec2(-radius * 0.19, radius * 0.03),
            center + vec2(-radius * 0.28, radius * 0.53),
            center + vec2(-radius * 0.50, radius * 0.37),
        ],
        Color32::from_rgb(72, 183, 122),
        Stroke::NONE,
    ));
    painter.add(Shape::convex_polygon(
        vec![
            center + vec2(radius * 0.16, -radius * 0.12),
            center + vec2(radius * 0.49, -radius * 0.30),
            center + vec2(radius * 0.65, -radius * 0.05),
            center + vec2(radius * 0.44, radius * 0.15),
            center + vec2(radius * 0.34, radius * 0.53),
            center + vec2(radius * 0.10, radius * 0.31),
        ],
        Color32::from_rgb(99, 191, 126),
        Stroke::NONE,
    ));
    orbit_path(
        painter,
        center,
        radius * 1.06,
        radius * 0.20,
        -0.72 + time * 0.02,
        Color32::from_rgba_unmultiplied(178, 226, 255, 190),
        1.1,
    );
    painter.circle_stroke(
        center,
        radius,
        Stroke::new(1.1, Color32::from_rgb(133, 208, 255)),
    );
}

/// A black lunar sky with a softly shaded moon and quiet drifting stars.
pub fn moon(painter: &Painter, rect: Rect, time: f32, animated: bool) {
    let t = if animated { time } else { 0.0 };
    gradient_sky(
        painter,
        rect,
        [
            Color32::from_rgb(3, 5, 12),
            Color32::from_rgb(8, 10, 20),
            Color32::from_rgb(13, 15, 27),
        ],
    );
    for i in 0..105 {
        let x = rect.left() + hash01(i, 51) * rect.width();
        let y = rect.top() + hash01(i, 52) * rect.height();
        let pulse = 0.32 + 0.68 * (t * (0.35 + hash01(i, 53)) + hash01(i, 54) * TAU).sin();
        painter.circle_filled(
            pos2(x, y),
            0.65 + hash01(i, 55) * 0.9,
            additive(Color32::from_rgb(202, 216, 241), pulse),
        );
    }
    let drift = if animated {
        (t * 0.07).sin() * rect.width() * 0.012
    } else {
        0.0
    };
    let center = pos2(
        rect.left() + rect.width() * 0.73 + drift,
        rect.top() + rect.height() * 0.36,
    );
    let radius = rect.height().min(rect.width()) * 0.19;
    painter.circle_filled(
        center,
        radius * 1.28,
        additive(Color32::from_rgb(142, 168, 207), 0.13),
    );
    painter.circle_filled(center, radius, Color32::from_rgb(190, 199, 216));
    painter.circle_filled(
        center - vec2(radius * 0.22, radius * 0.20),
        radius * 0.82,
        Color32::from_rgb(222, 226, 235),
    );
    let crater = Color32::from_rgba_unmultiplied(78, 91, 117, 115);
    for (i, (ox, oy, scale)) in [
        (-0.30, -0.25, 0.12),
        (0.18, -0.33, 0.075),
        (0.34, 0.06, 0.14),
        (-0.08, 0.26, 0.10),
        (-0.38, 0.16, 0.065),
    ]
    .into_iter()
    .enumerate()
    {
        painter.circle_filled(
            center + vec2(radius * ox, radius * oy),
            radius * scale,
            crater,
        );
        if i % 2 == 0 {
            painter.circle_stroke(
                center + vec2(radius * ox, radius * oy),
                radius * scale,
                Stroke::new(1.0, Color32::from_rgba_unmultiplied(237, 241, 248, 72)),
            );
        }
    }
}

fn gradient_sky(painter: &Painter, rect: Rect, colors: [Color32; 3]) {
    let mut mesh = Mesh::default();
    for (y, color) in [
        (rect.top(), colors[0]),
        (rect.top() + rect.height() * 0.56, colors[1]),
        (rect.bottom(), colors[2]),
    ] {
        mesh.colored_vertex(pos2(rect.left(), y), color);
        mesh.colored_vertex(pos2(rect.right(), y), color);
    }
    mesh.add_triangle(0, 1, 2);
    mesh.add_triangle(1, 3, 2);
    mesh.add_triangle(2, 3, 4);
    mesh.add_triangle(3, 5, 4);
    painter.add(Shape::mesh(mesh));
}

/// Sky color at height fraction `y` (0 = top), matching `sky()`.
fn sky_at(scene: &Scene, y: f32) -> Color32 {
    let [top, mid, horizon] = scene.sky;
    if y < 0.55 {
        lerp_color(top, mid, y / 0.55)
    } else {
        lerp_color(mid, horizon, (y - 0.55) / 0.45)
    }
}

fn sky(painter: &Painter, rect: Rect, scene: &Scene) {
    let [top, mid, horizon] = scene.sky;
    let mid_y = rect.top() + rect.height() * 0.55;
    let mut mesh = Mesh::default();
    for (y, color) in [(rect.top(), top), (mid_y, mid), (rect.bottom(), horizon)] {
        mesh.colored_vertex(pos2(rect.left(), y), color);
        mesh.colored_vertex(pos2(rect.right(), y), color);
    }
    for band in 0..2u32 {
        let i = band * 2;
        mesh.add_triangle(i, i + 1, i + 2);
        mesh.add_triangle(i + 1, i + 3, i + 2);
    }
    painter.add(Shape::mesh(mesh));
}

/// Tiny twinkling points; the brightest few get a four-point sparkle so
/// they read as stars, not snow.
fn stars(painter: &Painter, rect: Rect, t: f32, scene: &Scene) {
    for i in 0..STAR_COUNT {
        let pos = pos2(
            rect.left() + hash01(i, 1) * rect.width(),
            rect.top() + hash01(i, 2).powf(1.4) * rect.height() * STAR_BAND,
        );
        let twinkle = 0.5 + 0.5 * (t * (0.8 + hash01(i, 3) * 2.2) + hash01(i, 4) * TAU).sin();
        let brightness = hash01(i, 6);
        let strength = (0.2 + 0.6 * brightness * (0.4 + 0.6 * twinkle)) * scene.star_strength;
        painter.circle_filled(
            pos,
            0.45 + brightness * 0.55,
            additive(scene.snow, strength),
        );
        if brightness > 0.86 {
            let len = 2.5 + 3.5 * twinkle;
            let stroke = Stroke::new(0.8, additive(scene.snow, strength * 0.7));
            painter.line_segment([pos - vec2(len, 0.0), pos + vec2(len, 0.0)], stroke);
            painter.line_segment([pos - vec2(0.0, len), pos + vec2(0.0, len)], stroke);
        }
    }
}

/// A short streak somewhere in the upper sky, heading down-left or down-right.
fn shooting_star(painter: &Painter, rect: Rect, t: f32, period: f32, stream: u32, scene: &Scene) {
    let cycle = (t / period).floor();
    let seed = (cycle as u32).wrapping_mul(2).wrapping_add(stream * 7919);
    let start = cycle * period + hash01(seed, 20) * (period - SHOOTING_DURATION);
    let progress = (t - start) / SHOOTING_DURATION;
    if !(0.0..1.0).contains(&progress) {
        return;
    }
    let origin = pos2(
        rect.left() + rect.width() * (0.05 + 0.9 * hash01(seed, 21)),
        rect.top() + rect.height() * (0.03 + 0.3 * hash01(seed, 22)),
    );
    // Down at 20-40 degrees, to either side (heading inward from the edges).
    let angle = (20.0 + 20.0 * hash01(seed, 23)).to_radians();
    let side = if origin.x > rect.center().x {
        -1.0
    } else {
        1.0
    };
    let side = if hash01(seed, 24) < 0.25 { -side } else { side };
    let dir = vec2(side * angle.cos(), angle.sin());
    let travel = rect.width() * (0.14 + 0.12 * hash01(seed, 25));
    let head = origin + dir * travel * progress;
    let fade = (1.0 - progress) * progress.min(0.15) / 0.15;
    let tail = head - dir * (60.0 + 40.0 * progress);
    let mut mesh = Mesh::default();
    let normal = vec2(dir.y, -dir.x) * 1.2;
    mesh.colored_vertex(head + normal, additive(scene.snow, fade));
    mesh.colored_vertex(head - normal, additive(scene.snow, fade));
    mesh.colored_vertex(tail, Color32::TRANSPARENT);
    mesh.add_triangle(0, 1, 2);
    painter.add(Shape::mesh(mesh));
    painter.circle_filled(head, 1.3, additive(scene.snow, fade));
}

fn celestial(painter: &Painter, rect: Rect, scene: &Scene) {
    let center = pos2(
        rect.left() + rect.width() * 0.84,
        rect.top() + rect.height() * 0.13,
    );
    match scene.celestial {
        Celestial::Moon => {
            glow(
                painter,
                center,
                MOON_RADIUS * 4.0,
                scene.snow,
                0.35 * scene.star_strength.max(0.4),
            );
            painter.circle_filled(
                center,
                MOON_RADIUS,
                lerp_color(scene.snow, Color32::WHITE, 0.3),
            );
            // Crescent: cover part of the disc with the sky color behind it.
            let y = (center.y - rect.top()) / rect.height();
            let shadow = center + vec2(MOON_RADIUS * 0.55, -MOON_RADIUS * 0.25);
            painter.circle_filled(shadow, MOON_RADIUS * 0.92, sky_at(scene, y));
        }
        Celestial::Sun => {
            for (r, a) in [(170.0, 0.10), (90.0, 0.16), (40.0, 0.35)] {
                painter.circle_filled(center, r, Color32::from_white_alpha((255.0 * a) as u8));
            }
        }
    }
}

/// A curtain of light: bright lower edge fading upward, drifting sideways.
fn aurora_ribbon(painter: &Painter, rect: Rect, t: f32, k: f32, a: &Aurora, strength: f32) {
    let base_y = rect.top() + rect.height() * a.y;
    let mut mesh = Mesh::default();
    let columns = (rect.width() / AURORA_STEP).ceil() as u32 + 1;
    for c in 0..columns {
        let x = rect.left() + c as f32 * AURORA_STEP;
        let phase = x * 0.005 * a.speed + t * 0.12 * a.speed + k * 2.1;
        let y = base_y + 22.0 * phase.sin() + 11.0 * (phase * 2.3 + k).sin();
        let pulse = 0.5 + 0.5 * (x * 0.004 + t * 0.25 + k * 1.7).sin();
        let alpha = a.brightness * strength * (0.35 + 0.65 * pulse);
        let top = a.height * (0.75 + 0.25 * (phase * 1.7).sin());
        mesh.colored_vertex(pos2(x, y - top), Color32::TRANSPARENT);
        mesh.colored_vertex(pos2(x, y), additive(a.color, alpha));
        mesh.colored_vertex(pos2(x, y + 10.0), Color32::TRANSPARENT);
        if c > 0 {
            let (p, n) = ((c - 1) * 3, c * 3);
            for row in 0..2 {
                mesh.add_triangle(p + row, n + row, p + row + 1);
                mesh.add_triangle(n + row, n + row + 1, p + row + 1);
            }
        }
    }
    painter.add(Shape::mesh(mesh));
}
