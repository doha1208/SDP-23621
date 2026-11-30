package engine;

import java.awt.Color;
import java.awt.Graphics;

/**
 * Pixel flames licking up behind the score while the score boost runs, so
 * it is clear at a glance that every kill is worth more right now.
 * Stateless: the flicker comes from the clock.
 */
public final class ScoreFire {

	/** Size of one flame pixel (px). */
	private static final int PIXEL = 2;
	/** Shortest and tallest flame tongue (px). */
	private static final int MIN_HEIGHT = 8;
	private static final int MAX_HEIGHT = 22;
	/** Embers rising above the flames. */
	private static final int EMBERS = 7;
	/** How long an ember takes to rise and fade (ms). */
	private static final int EMBER_LIFE = 700;

	/** Flame colours from the base (deep red) to the tips (pale yellow). */
	private static final Color[] SHADES = {
			new Color(150, 20, 10, 230), new Color(215, 45, 15, 230),
			new Color(255, 95, 20, 220), new Color(255, 150, 30, 210),
			new Color(255, 205, 60, 190), new Color(255, 240, 150, 160) };
	/** Score text colours it flickers between while burning. */
	private static final Color TEXT_HOT = new Color(255, 230, 90);
	private static final Color TEXT_WARM = new Color(255, 160, 40);

	private ScoreFire() {
	}

	/**
	 * Draws the flames; call before the score text so the text stays on top.
	 *
	 * @param g        Graphics to draw on.
	 * @param left     Left edge of the text.
	 * @param right    Right edge of the text.
	 * @param baseline Baseline of the text; flames rise from just below it.
	 * @param now      Current time (ms).
	 */
	public static void draw(final Graphics g, final int left, final int right,
			final int baseline, final long now) {
		int bottom = baseline + 4;
		double time = now / 1000.0;
		for (int x = left - 4; x < right + 4; x += PIXEL) {
			// Two waves at different speeds make the tongues dance.
			double wave = Math.sin(x * 0.45 + time * 9)
					+ 0.6 * Math.sin(x * 0.17 - time * 5.3)
					+ 0.4 * Math.sin(x * 1.3 + time * 13);
			double share = (wave + 2) / 4;
			// Flames are lower at the ends of the text.
			double edge = Math.min(1, Math.min(x - (left - 4),
					right + 4 - x) / 10.0);
			int height = (int) Math.round((MIN_HEIGHT + (MAX_HEIGHT
					- MIN_HEIGHT) * Math.max(0, Math.min(1, share)))
					* (0.45 + 0.55 * edge));
			height -= height % PIXEL;
			for (int y = 0; y < height; y += PIXEL) {
				int shade = Math.min(SHADES.length - 1,
						y * SHADES.length / Math.max(1, height));
				g.setColor(SHADES[shade]);
				g.fillRect(x, bottom - y - PIXEL, PIXEL, PIXEL);
			}
		}
		// Embers drift up from the flames and go out.
		for (int i = 0; i < EMBERS; i++) {
			long t = (now + i * EMBER_LIFE / EMBERS) % EMBER_LIFE;
			double life = (double) t / EMBER_LIFE;
			long round = (now + i * EMBER_LIFE / EMBERS) / EMBER_LIFE;
			int span = Math.max(1, right - left);
			int x = left + (int) ((round * 37 + i * 53) % span);
			int y = bottom - MAX_HEIGHT + 2 - (int) Math.round(life * 12);
			if (y < 1)
				continue;
			g.setColor(life < 0.5 ? SHADES[5] : SHADES[3]);
			g.fillRect(x, y, PIXEL, PIXEL);
		}
	}

	/** @return Score text colour this frame: flickering yellow-orange. */
	public static Color textColor(final long now) {
		return (now / 90) % 3 == 0 ? TEXT_WARM : TEXT_HOT;
	}
}
