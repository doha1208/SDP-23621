package engine;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;

/**
 * An icy shockwave that sweeps the whole field when the freeze item is
 * picked up: a bright ring grows from the ship until it passes every
 * corner, leaving a short frosty tint behind it and snow sparkles on its
 * edge.
 */
public final class FreezeWave {

	/** Time the ring takes to cross the field (ms). */
	private static final int DURATION = 750;
	/** A new wave within this time of the last one is ignored (ms). */
	private static final int RETRIGGER_GAP = 200;
	/** Thickness of the main ring (px). */
	private static final float RING_WIDTH = 6f;
	/** Sparkles along the ring. */
	private static final int SPARKLES = 28;

	private static final Color ICE = new Color(0, 255, 255);
	private static final Color ICE_LIGHT = new Color(210, 255, 255);

	/** Start time of the current wave (ms), 0 when none. */
	private long start;
	/** Where the wave started. */
	private int originX;
	private int originY;

	/** Starts a wave from a point now. */
	public void trigger(final int x, final int y) {
		trigger(x, y, System.currentTimeMillis());
	}

	/** Starts a wave from a point at a given time (for tests). */
	public void trigger(final int x, final int y, final long now) {
		if (this.start != 0 && now - this.start < RETRIGGER_GAP)
			return;
		this.start = now;
		this.originX = x;
		this.originY = y;
	}

	/** @return True while a wave is on screen. */
	public boolean isActive(final long now) {
		return this.start != 0 && now - this.start < DURATION;
	}

	/** Removes the wave. */
	public void clear() {
		this.start = 0;
	}

	/**
	 * Draws the wave.
	 *
	 * @param target Graphics to draw on.
	 * @param top    Top of the field; the wave stays below it.
	 * @param width  Field width.
	 * @param height Field height.
	 * @param now    Current time (ms).
	 */
	public void draw(final Graphics target, final int top, final int width,
			final int height, final long now) {
		if (!isActive(now))
			return;
		double p = (double) (now - this.start) / DURATION;
		double eased = 1 - (1 - p) * (1 - p) * (1 - p);
		double reach = Math.max(
				Math.max(Math.hypot(this.originX, this.originY - top),
						Math.hypot(width - this.originX, this.originY - top)),
				Math.max(Math.hypot(this.originX, height - this.originY),
						Math.hypot(width - this.originX, height - this.originY)))
				+ RING_WIDTH * 2;
		int radius = (int) Math.round(reach * eased);
		double fade = 1 - p * p;

		Graphics2D g = (Graphics2D) target.create();
		try {
			g.clipRect(0, top, width, height - top);
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					RenderingHints.VALUE_ANTIALIAS_ON);
			// Frost left behind inside the ring.
			g.setColor(alpha(ICE, (int) (45 * fade)));
			g.fillOval(this.originX - radius, this.originY - radius,
					radius * 2, radius * 2);
			Stroke old = g.getStroke();
			// Soft outer glow, the main ring, then a thin bright edge.
			ring(g, radius, RING_WIDTH * 3, alpha(ICE, (int) (60 * fade)));
			ring(g, radius, RING_WIDTH, alpha(ICE, (int) (220 * fade)));
			ring(g, radius - 2, 2f, alpha(ICE_LIGHT, (int) (255 * fade)));
			// A second, smaller ring trails behind the first.
			int inner = (int) Math.round(radius * 0.72);
			ring(g, inner, 2f, alpha(ICE, (int) (150 * fade)));
			g.setStroke(old);
			// Snow sparkles riding the ring.
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					RenderingHints.VALUE_ANTIALIAS_OFF);
			g.setColor(alpha(ICE_LIGHT, (int) (255 * fade)));
			for (int i = 0; i < SPARKLES; i++) {
				double angle = 2 * Math.PI * i / SPARKLES + p * 0.6;
				int sx = this.originX + (int) Math.round(Math.cos(angle) * radius);
				int sy = this.originY + (int) Math.round(Math.sin(angle) * radius);
				g.fillRect(sx - 3, sy, 7, 1);
				g.fillRect(sx, sy - 3, 1, 7);
				g.fillRect(sx - 1, sy - 1, 3, 3);
			}
		} finally {
			g.dispose();
		}
	}

	private void ring(final Graphics2D g, final int radius, final float width,
			final Color color) {
		if (radius <= 0 || color.getAlpha() <= 0)
			return;
		g.setStroke(new BasicStroke(width));
		g.setColor(color);
		g.drawOval(this.originX - radius, this.originY - radius, radius * 2,
				radius * 2);
	}

	private static Color alpha(final Color color, final int alpha) {
		return new Color(color.getRed(), color.getGreen(), color.getBlue(),
				Math.max(0, Math.min(255, alpha)));
	}
}
