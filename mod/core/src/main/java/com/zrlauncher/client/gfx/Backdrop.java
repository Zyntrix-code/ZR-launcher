package com.zrlauncher.client.gfx;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.TitlePanorama;
import com.zrlauncher.client.style.Style;

/**
 * The animated Zr night behind menus: sky, aurora, stars, moon,
 * mountains and falling snow, matching the launcher. Everything is
 * computed from the clock, so there's no state to keep.
 */
public final class Backdrop {
	private static final int STARS = 60;
	private static final int FLAKES = 80;
	private static final int AURORA_STEP = 3;
	private static final int MOUNTAIN_STEP = 2;
	private static String imagePath;
	private static String imageHash;
	private static int imageWidth;
	private static int imageHeight;
	private static boolean imageRegistered;

	private Backdrop() {}

	public static void render(Gfx g, Style s) {
		String launcherTheme = TitlePanorama.launcherTheme();
		if ("space".equals(launcherTheme)) {
			space(g);
			return;
		}
		if ("moon".equals(launcherTheme)) {
			moonTheme(g);
			return;
		}
		if (customImage(g)) return;
		int w = g.width();
		int h = g.height();
		double t = (System.currentTimeMillis() % 3600000L) / 1000.0;
		g.gradient(0, 0, w, h, s.skyTop, s.skyBottom);
		stars(g, w, h, t);
		moon(g, s, (int) (w * 0.82), (int) (h * 0.17), Math.max(6, h / 26), h);
		aurora(g, s, w, h, t);
		mountains(g, w, h, 0.66, 0.20, 7, 3, s.mountainsBack);
		mountains(g, w, h, 0.80, 0.16, 11, 5, s.mountainsFront);
		snow(g, w, h, t);
	}

	private static void space(Gfx g) {
		int w = g.width();
		int h = g.height();
		double t = (System.currentTimeMillis() % 3600000L) / 1000.0;
		g.gradient(0, 0, w, h, 0xFF040718, 0xFF211242);
		for (int i = 0; i < 150; i++) {
			int x = (int) (rand(i + 1700) * w);
			int y = (int) (rand(i + 2100) * h);
			float twinkle = (float) (0.42 + 0.52 * Math.sin(t * (0.35 + rand(i + 2500)) + i));
			int size = i % 11 == 0 ? 3 : 2;
			g.fill(x, y, x + size, y + size, Draw.alpha(i % 7 == 0 ? 0xFFB9C8FF : 0xFFE6EEFF, twinkle));
		}

		int unit = Math.min(w, h);
		int gx = (int) (w * 0.42);
		int gy = (int) (h * 0.52);
		Draw.disc(g, gx, gy, unit / 4, 0x223D43B8);
		Draw.disc(g, gx, gy, unit / 7, 0x334F56D9);
		for (int arm = 0; arm < 3; arm++) {
			for (int step = 0; step < 88; step++) {
				double theta = step / 87.0 * 5.6;
				double radius = unit * (0.018 + theta * 0.031);
				double angle = theta * 1.18 + arm * Math.PI * 2 / 3 + t * 0.018;
				int x = gx + (int) (Math.cos(angle) * radius * 1.65);
				int y = gy + (int) (Math.sin(angle) * radius * 0.78);
				int color = arm == 0 ? 0xFF76BFFF : arm == 1 ? 0xFFB28AFF : 0xFF75DDEB;
				g.fill(x, y, x + 2, y + 2, Draw.alpha(color, (float) (0.62 + rand(step + arm * 91) * 0.34)));
			}
		}
		Draw.disc(g, gx, gy, Math.max(3, unit / 38), 0xFFFFDCC4);
		Draw.disc(g, gx, gy, Math.max(2, unit / 65), 0xFFFFFFFF);

		int hx = (int) (w * 0.78);
		int hy = (int) (h * 0.36);
		int hr = Math.max(8, unit / 14);
		Draw.disc(g, hx, hy, hr * 2, 0x33FF805D);
		for (int i = 0; i < 100; i++) {
			double a = i / 100.0 * Math.PI * 2;
			int x = hx + (int) (Math.cos(a) * hr * 1.75);
			int y = hy + (int) (Math.sin(a) * hr * 0.62);
			int color = i % 3 == 0 ? 0xFFFFC287 : 0xFF8EAFFF;
			g.fill(x - 1, y - 1, x + 2, y + 2, color);
		}
		Draw.disc(g, hx, hy, hr, 0xFF010208);
		Draw.disc(g, hx, hy, hr - 2, 0xFF050613);

		int sx = (int) (w * 0.16);
		int sy = (int) (h * 0.28);
		int sr = Math.max(7, unit / 20);
		planetRing(g, sx, sy, sr * 2, sr / 2, -0.36 + t * 0.025, 0xFFDAB993);
		Draw.disc(g, sx, sy, sr, 0xFFD09D6C);
		Draw.disc(g, sx - sr / 4, sy - sr / 4, sr * 3 / 4, 0xFFF1C992);

		int ex = (int) (w * 0.80);
		int ey = (int) (h * 0.76);
		int er = Math.max(9, unit / 15);
		Draw.disc(g, ex, ey, er + 5, 0x3378BFFF);
		Draw.disc(g, ex, ey, er, 0xFF1767B5);
		Draw.disc(g, ex - er / 4, ey - er / 4, er * 3 / 4, 0xFF369BDA);
		Draw.disc(g, ex - er / 3, ey - er / 4, Math.max(3, er / 3), 0xFF62B77A);
		Draw.disc(g, ex + er / 3, ey + er / 5, Math.max(3, er / 4), 0xFF80C981);
		planetRing(g, ex, ey, er * 2, er / 5, -0.72 + t * 0.02, 0x99B9E7FF);
	}

	private static void planetRing(Gfx g, int cx, int cy, int rx, int ry, double rotation, int color) {
		for (int i = 0; i < 88; i++) {
			double angle = i / 88.0 * Math.PI * 2;
			double x = Math.cos(angle) * rx;
			double y = Math.sin(angle) * ry;
			int px = cx + (int) (x * Math.cos(rotation) - y * Math.sin(rotation));
			int py = cy + (int) (x * Math.sin(rotation) + y * Math.cos(rotation));
			g.fill(px, py, px + 2, py + 2, color);
		}
	}

	private static void moonTheme(Gfx g) {
		int w = g.width();
		int h = g.height();
		double t = (System.currentTimeMillis() % 3600000L) / 1000.0;
		g.gradient(0, 0, w, h, 0xFF03050C, 0xFF0D0F1B);
		for (int i = 0; i < 75; i++) {
			int x = (int) (rand(i + 2700) * w);
			int y = (int) (rand(i + 3100) * h);
			float twinkle = (float) (0.35 + 0.45 * Math.sin(t * (0.3 + rand(i + 3500)) + i));
			g.fill(x, y, x + 2, y + 2, Draw.alpha(0xFFD9E2F5, twinkle));
		}
		int r = Math.max(22, Math.min(w, h) / 5);
		int x = (int) (w * 0.73 + Math.sin(t * 0.07) * w * 0.012);
		int y = (int) (h * 0.37);
		Draw.disc(g, x, y, r + 12, 0x334F6689);
		Draw.disc(g, x, y, r, 0xFFC7CFDF);
		Draw.disc(g, x - r / 5, y - r / 5, r * 4 / 5, 0xFFE3E7F0);
		Draw.disc(g, x - r / 3, y - r / 4, Math.max(2, r / 10), 0x66808BA1);
		Draw.disc(g, x + r / 4, y - r / 3, Math.max(2, r / 13), 0x66768098);
		Draw.disc(g, x + r / 3, y + r / 6, Math.max(3, r / 8), 0x66768098);
		Draw.disc(g, x - r / 8, y + r / 3, Math.max(2, r / 12), 0x66808BA1);
	}

	/** Draw the picture chosen in the launcher behind the game's Zr screens. */
	private static boolean customImage(Gfx g) {
		File file = TitlePanorama.chosen();
		if (file == null || !file.isFile()) return false;
		String path = file.getAbsolutePath();
		if (!path.equals(imagePath)) {
			imagePath = path;
			imageHash = null;
			imageWidth = imageHeight = 0;
			imageRegistered = false;
			try {
				byte[] source = Files.readAllBytes(file.toPath());
				java.awt.image.BufferedImage decoded = javax.imageio.ImageIO.read(new ByteArrayInputStream(source));
				if (decoded == null) return false;
				imageWidth = decoded.getWidth();
				imageHeight = decoded.getHeight();
				java.io.ByteArrayOutputStream encoded = new java.io.ByteArrayOutputStream();
				if (!javax.imageio.ImageIO.write(decoded, "png", encoded)) return false;
				byte[] png = encoded.toByteArray();
				byte[] digest = MessageDigest.getInstance("SHA-1").digest(png);
				StringBuilder hex = new StringBuilder(40);
				for (byte b : digest) hex.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
				imageHash = hex.toString();
				ZrClient.platform().registerTexture(imageHash, png, false);
				imageRegistered = true;
			} catch (Exception error) {
				ZrClient.platform().log(true, "Couldn't load launcher background picture: " + error);
				return false;
			}
		}
		if (!imageRegistered || imageHash == null || imageWidth <= 0 || imageHeight <= 0
				|| !ZrClient.looks().texture(imageHash)) return false;
		g.texture("look:" + imageHash, 0, 0, g.width(), g.height(), 0, 0,
				imageWidth, imageHeight, imageWidth, imageHeight);
		return true;
	}

	/** A crescent: a disc with a sky-colored disc over one side. */
	private static void moon(Gfx g, Style s, int x, int y, int r, int h) {
		Draw.disc(g, x, y, r, 0xFFEFF6FF);
		int sky = Draw.mix(s.skyTop, s.skyBottom, (y - 2) / (float) h);
		Draw.disc(g, x + Math.max(3, r / 2), y - 2, r, sky);
	}

	/** A deterministic pseudo-random number in [0, 1). */
	private static double rand(int seed) {
		double v = Math.sin(seed * 12.9898 + 78.233) * 43758.5453;
		return v - Math.floor(v);
	}

	private static void stars(Gfx g, int w, int h, double t) {
		for (int i = 0; i < STARS; i++) {
			int x = (int) (rand(i) * w);
			int y = (int) (rand(i + 500) * h * 0.55);
			float twinkle = (float) (0.35 + 0.35 * Math.sin(t * (0.6 + rand(i + 900)) + i));
			g.fill(x, y, x + 1, y + 1, Draw.alpha(0xFFFFFFFF, twinkle));
		}
	}

	private static void aurora(Gfx g, Style s, int w, int h, double t) {
		int clear = s.aurora & 0x00FFFFFF;
		int band = Math.max(8, (int) (h * 0.12));
		for (int x = 0; x < w; x += AURORA_STEP) {
			double wave = Math.sin(x * 0.018 + t * 0.25) * 0.6 + Math.sin(x * 0.043 - t * 0.17) * 0.4;
			int cy = (int) (h * 0.24 + wave * h * 0.06);
			float strength = (float) (0.45 + 0.55 * Math.sin(x * 0.011 + t * 0.13));
			int c = Draw.alpha(s.aurora, strength);
			g.gradient(x, cy - band, x + AURORA_STEP, cy, clear, c);
			g.gradient(x, cy, x + AURORA_STEP, cy + band / 3, c, clear);
		}
	}

	/** A ridge of peaks from {@code base} (fraction of height) up by {@code height}. */
	private static void mountains(Gfx g, int w, int h, double base, double height, int peaks, int seed, int color) {
		int baseY = (int) (h * base);
		double[] centers = new double[peaks];
		double[] widths = new double[peaks];
		double[] heights = new double[peaks];
		for (int i = 0; i < peaks; i++) {
			centers[i] = (i + rand(seed * 31 + i)) / peaks * w;
			widths[i] = w / (double) peaks * (0.7 + rand(seed * 17 + i) * 0.8);
			heights[i] = 0.45 + rand(seed * 7 + i) * 0.55;
		}
		g.beginFills(color);
		try {
			for (int x = 0; x < w; x += MOUNTAIN_STEP) {
				double top = 0;
				for (int i = 0; i < peaks; i++) {
					top = Math.max(top, heights[i] * (1 - Math.abs(x - centers[i]) / widths[i]));
				}
				int y = baseY - (int) (top * h * height);
				g.fill(x, y, x + MOUNTAIN_STEP, h, color);
			}
		} finally {
			g.endFills();
		}
	}

	private static void snow(Gfx g, int w, int h, double t) {
		for (int i = 0; i < FLAKES; i++) {
			double speed = 6 + rand(i + 100) * 14;
			double fall = rand(i + 200) * (h + 10) + t * speed;
			int y = (int) (fall % (h + 10)) - 5;
			int x = (int) (rand(i + 300) * w + Math.sin(t * 0.7 + i) * 6);
			int size = i % 4 == 0 ? 2 : 1;
			float a = (float) (0.35 + rand(i + 400) * 0.5);
			g.fill(x, y, x + size, y + size, Draw.alpha(0xFFFFFFFF, a));
		}
	}
}
