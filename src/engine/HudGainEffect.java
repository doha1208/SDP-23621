package engine;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;

/**
 * A "+N" that pops up beside a HUD counter (score, gold) when it goes up,
 * rises a little and fades, while the counter itself briefly pulses.
 *
 * Gains that come in quick succession are added to the newest popup, so a
 * burst of kills shows one growing number instead of a pile of them. A
 * small fixed pool is reused, so nothing is created while playing.
 */
public final class HudGainEffect {

	/** Popups on screen at once; the oldest is reused when full. */
	private static final int MAX_POPUPS = 4;
	/** Life of a popup (ms). */
	private static final int LIFETIME = 750;
	/** Share of the life spent fully visible before fading. */
	private static final double SOLID_SHARE = 0.45;
	/** Gains closer together than this go into the same popup (ms). */
	private static final int MERGE_WINDOW = 250;
	/** How far a popup rises over its life (px). */
	private static final int RISE = 10;
	/** Time the counter pulses after a gain (ms). */
	private static final int PULSE_TIME = 220;
	/** Font size of the popup. */
	private static final float FONT_SIZE = 11f;

	/** Colour of the popup text. */
	private final Color color;
	/** Start time of each popup (ms), 0 when unused. */
	private final long[] starts = new long[MAX_POPUPS];
	/** Amount shown by each popup. */
	private final int[] amounts = new int[MAX_POPUPS];
	/** Index of the newest popup, -1 before the first gain. */
	private int newest = -1;
	/** Time of the last gain (ms). */
	private long lastGain = Long.MIN_VALUE / 2;
	/** Font the popup size was made from, and the derived popup font. */
	private Font baseFont;
	private Font font;

	/**
	 * @param color Colour of the "+N" text.
	 */
	public HudGainEffect(final Color color) {
		this.color = color;
	}

	/** Shows a gain now. Amounts of zero or less are ignored. */
	public void add(final int amount) {
		add(amount, System.currentTimeMillis());
	}

	/** Shows a gain at a given time (for tests). */
	public void add(final int amount, final long now) {
		if (amount <= 0)
			return;
		this.lastGain = now;
		if (this.newest >= 0 && now - this.starts[this.newest] < MERGE_WINDOW) {
			this.amounts[this.newest] += amount;
			return;
		}
		int slot = 0;
		for (int i = 1; i < MAX_POPUPS; i++)
			if (this.starts[i] < this.starts[slot])
				slot = i;
		this.starts[slot] = now;
		this.amounts[slot] = amount;
		this.newest = slot;
	}

	/** Removes every popup, for example when a level restarts. */
	public void clear() {
		for (int i = 0; i < MAX_POPUPS; i++)
			this.starts[i] = 0;
		this.newest = -1;
		this.lastGain = Long.MIN_VALUE / 2;
	}

	/**
	 * @param now Current time (ms).
	 * @return How strongly the counter should pulse, 1 right after a gain
	 *         down to 0.
	 */
	public double pulse(final long now) {
		long t = now - this.lastGain;
		if (t < 0 || t >= PULSE_TIME)
			return 0;
		return 1 - (double) t / PULSE_TIME;
	}

	/**
	 * Draws the popups beside a counter.
	 *
	 * @param g           Graphics to draw on.
	 * @param base        Game font; the popup size is made from it once.
	 * @param anchorX     X the popups line up on.
	 * @param rightAlign  True to end the text at anchorX, false to start it
	 *                    there.
	 * @param baselineY   Baseline of the counter; popups start there.
	 * @param now         Current time (ms).
	 */
	public void draw(final Graphics g, final Font base, final int anchorX,
			final boolean rightAlign, final int baselineY, final long now) {
		if (g == null || base == null)
			return;
		if (base != this.baseFont) {
			this.baseFont = base;
			this.font = base.deriveFont(FONT_SIZE);
		}
		g.setFont(this.font);
		FontMetrics metrics = g.getFontMetrics();
		for (int i = 0; i < MAX_POPUPS; i++) {
			long t = now - this.starts[i];
			if (this.starts[i] == 0 || t < 0 || t >= LIFETIME)
				continue;
			double p = (double) t / LIFETIME;
			double eased = 1 - (1 - p) * (1 - p);
			int alpha = p < SOLID_SHARE ? 255
					: (int) Math.round(255 * (1 - (p - SOLID_SHARE)
							/ (1 - SOLID_SHARE)));
			String text = "+" + this.amounts[i];
			int x = rightAlign ? anchorX - metrics.stringWidth(text) : anchorX;
			int y = baselineY - (int) Math.round(RISE * eased);
			g.setColor(new Color(0, 0, 0, alpha));
			g.drawString(text, x + 1, y + 1);
			g.setColor(new Color(this.color.getRed(), this.color.getGreen(),
					this.color.getBlue(), alpha));
			g.drawString(text, x, y);
		}
	}
}
