package engine;

import java.awt.Color;
import java.awt.Graphics;

/**
 * Comet trail behind a player bullet: soft glow plus fading orange
 * blocks below it. Look only.
 * AUTHORED BY: VFX TEAM (Effection)
 */
public final class BulletTrail {

    /** Trail colours, hot to cool. */
    private static final Color[] COLORS = {
			new Color(255, 240, 150), new Color(255, 205, 60),
			new Color(255, 165, 30), new Color(255, 135, 20),
			new Color(250, 105, 10), new Color(230, 75, 10),
			new Color(190, 45, 5) };
    /** The same trail in blue, for full bullet power (Team Entities). */
    private static final Color[] BLUE_COLORS = {
			new Color(215, 240, 255), new Color(140, 205, 255),
			new Color(90, 170, 255), new Color(60, 140, 255),
			new Color(40, 110, 240), new Color(30, 80, 210),
			new Color(20, 50, 160) };
	/** Bullet colour at full bullet power. */
	public static final Color POWER_BLUE = new Color(80, 160, 255);
	/** Glow and ember colours at full bullet power. */
	private static final Color BLUE_GLOW = new Color(70, 150, 255, 90);
	private static final Color BLUE_EMBER = new Color(110, 180, 255);
    /** Height of one trail block in pixels. */
    private static final int SEGMENT = 4;
	/** Glow colour around the bullet. */
	private static final Color GLOW = new Color(255, 150, 40, 90);
	/** Ember colour. */
	private static final Color EMBER = new Color(255, 120, 20);
	/** Max embers per frame. */
	private static final int EMBERS = 3;

    /** Not instantiable. */
    private BulletTrail() {
    }

    /**
     * Draws the trail. Call before the bullet so the bullet stays on top.
     *
     * @param g      Graphics to draw on.
     * @param x      Bullet x.
     * @param y      Bullet y.
     * @param width  Bullet width.
     * @param height Bullet height.
     */
	public static void draw(final Graphics g, final int x, final int y,
                            final int width, final int height) {
		draw(g, x, y, width, height, false);
	}

    /**
     * Draws the trail on either side (Team Entities: the spread back shot
     * flies down, so its trail goes above it).
     *
     * @param flyingDown True when the bullet moves down the screen.
     */
	public static void draw(final Graphics g, final int x, final int y,
                            final int width, final int height,
                            final boolean flyingDown) {
		draw(g, x, y, width, height, flyingDown, 0);
	}

    /**
     * Draws the trail, shifted from orange toward blue by bullet power
     * (Team Entities).
     *
     * @param power Bullet power share, 0 (orange) to 1 (blue).
     */
	public static void draw(final Graphics g, final int x, final int y,
                            final int width, final int height,
                            final boolean flyingDown, final double power) {
		if (g == null)
			return;
		float p = (float) Math.max(0, Math.min(1, power));
		int n = COLORS.length;
		int centerX = x + width / 2;

		// Glow around the bullet.
		g.setColor(mix(GLOW, BLUE_GLOW, p));
		g.fillRect(x - 3, y - 3, width + 6, height + 6);

		// Flame: wide orange outer layer + thin bright core.
		for (int i = 0; i < n; i++) {
			float k = i / (float) n;
			int ty = flyingDown ? y + 2 - (i + 1) * SEGMENT
					: y + height - 2 + i * SEGMENT;
			int flicker = (int) (Math.random() * 3) - 1;
			int outerW = Math.max(2, (int) ((width + 4) * (1f - k)) + flicker);
			int innerW = Math.max(1, outerW / 2);
			Color outer = mix(COLORS[Math.min(i + 1, n - 1)],
					BLUE_COLORS[Math.min(i + 1, n - 1)], p);
			Color inner = mix(COLORS[i], BLUE_COLORS[i], p);
			g.setColor(alpha(outer, (int) (170 * (1f - k))));
			g.fillRect(centerX - outerW / 2 + flicker, ty, outerW, SEGMENT);
			g.setColor(alpha(inner, (int) (230 * (1f - k))));
			g.fillRect(centerX - innerW / 2, ty, innerW, SEGMENT);
		}

		// Embers: small sparks that drift off the trail.
		int trailLen = n * SEGMENT;
		for (int e = 0; e < EMBERS; e++) {
			if (Math.random() < 0.5)
				continue;
			int spread = width + 6;
			int ex = centerX - spread / 2 + (int) (Math.random() * spread);
			int dist = (int) (Math.random() * trailLen);
			int ey = flyingDown ? y - 2 - dist : y + height + dist;
			int a = (int) (255 * (1f - dist / (float) trailLen));
			g.setColor(alpha(mix(EMBER, BLUE_EMBER, p), a));
			g.fillRect(ex, ey, 2, 2);
		}
	}

	/**
	 * Returns the colour between a and b (p 0 = a, 1 = b), alpha too. The
	 * hue turns round the colour wheel (orange to pink to violet to blue),
	 * so the steps between stay vivid instead of going grey.
	 */
	static Color mix(final Color a, final Color b, final float p) {
		if (p <= 0)
			return a;
		if (p >= 1)
			return b;
		float[] ha = Color.RGBtoHSB(a.getRed(), a.getGreen(), a.getBlue(), null);
		float[] hb = Color.RGBtoHSB(b.getRed(), b.getGreen(), b.getBlue(), null);
		// Always backwards round the wheel (orange, red, pink, violet, blue),
		// so every part of the trail passes the same colours.
		float turn = hb[0] - ha[0];
		if (turn > 0f)
			turn -= 1f;
		float hue = ha[0] + turn * p;
		int rgb = Color.HSBtoRGB(hue - (float) Math.floor(hue),
				ha[1] + (hb[1] - ha[1]) * p, ha[2] + (hb[2] - ha[2]) * p);
		return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF,
				Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * p));
	}

	/** Returns c with alpha a. */
    private static Color alpha(final Color c, final int a) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(),
				Math.max(0, Math.min(255, a)));
	}
}