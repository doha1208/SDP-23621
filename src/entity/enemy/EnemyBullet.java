package entity.enemy;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import engine.DrawManager;
import engine.DrawManager.SpriteType;
import entity.Entity;
import entity.Hit;

/**
 * A bullet fired by an enemy. Kept separate from {@link entity.Bullet},
 * which the player uses, so enemy shots can fly in any direction without
 * changing the shared bullet class. Moves with sub-pixel precision so aimed
 * shots keep their angle, and is drawn and hit-tested along its direction
 * of flight.
 */
public final class EnemyBullet extends Entity implements Hit.Shaped {

	/** Thickness of the bullet (its width when flying straight down). */
	public static final int WIDTH = 6;
	/** Length of the bullet (its height when flying straight down). */
	public static final int HEIGHT = 10;

	/** Exact x of the upper left corner. */
	private double x;
	/** Exact y of the upper left corner. */
	private double y;
	/** Horizontal speed, pixels per frame, positive is right. */
	private final double velocityX;
	/** Vertical speed, pixels per frame, positive is down. */
	private final double velocityY;
	/** Frames since it was fired; drives the blinking. */
	private int age;

	/**
	 * @param centerX   Center x where the bullet appears.
	 * @param centerY   Center y where the bullet appears.
	 * @param velocityX Horizontal speed, pixels per frame.
	 * @param velocityY Vertical speed, pixels per frame.
	 */
	public EnemyBullet(final double centerX, final double centerY,
			final double velocityX, final double velocityY) {
		super((int) Math.round(centerX - boxWidth(velocityX, velocityY) / 2.0),
				(int) Math.round(centerY - boxHeight(velocityX, velocityY) / 2.0),
				boxWidth(velocityX, velocityY), boxHeight(velocityX, velocityY),
				Color.WHITE);
		this.spriteType = SpriteType.EnemyBullet;
		this.x = centerX - this.width / 2.0;
		this.y = centerY - this.height / 2.0;
		this.velocityX = velocityX;
		this.velocityY = velocityY;
		// A bullet that does not move is drawn pointing down.
		boolean moving = velocityX != 0 || velocityY != 0;
		this.shape = shapeFor(moving ? velocityX : 0, moving ? velocityY : 1);
	}

	/**
	 * Hit box that follows the direction: 6x10 straight down, 10x6 sideways,
	 * about 9x9 diagonally.
	 */
	private static int boxWidth(final double vx, final double vy) {
		double speed = Math.hypot(vx, vy);
		double across = speed > 0 ? Math.abs(vx) / speed : 0;
		return (int) Math.round(WIDTH + (HEIGHT - WIDTH) * across);
	}

	private static int boxHeight(final double vx, final double vy) {
		double speed = Math.hypot(vx, vy);
		double down = speed > 0 ? Math.abs(vy) / speed : 1;
		return (int) Math.round(WIDTH + (HEIGHT - WIDTH) * down);
	}

	/** Moves the bullet one frame. */
	public void update() {
		this.x += this.velocityX;
		this.y += this.velocityY;
		this.positionX = (int) Math.round(this.x);
		this.positionY = (int) Math.round(this.y);
		this.age++;
	}

	/**
	 * Draws the bullet pointing where it flies: a rounded pellet with a
	 * blinking red-to-yellow rim, a darker tail and a pale core that leans to the
	 * front, so it reads as an enemy shot and shows its direction.
	 *
	 * The pixels are worked out once for the bullet's direction and moved
	 * as one piece, so a diagonal bullet keeps the same shape while it flies.
	 *
	 * @param drawManager Drawing target.
	 */
	public void draw(final DrawManager drawManager) {
		int centerX = (int) Math.round(this.x + this.width / 2.0);
		int centerY = (int) Math.round(this.y + this.height / 2.0);
		for (int[] run : this.shape)
			drawManager.fillBox(centerX + run[0], centerY + run[1], run[2], 1,
					PALETTES[this.age % BLINK_FRAMES][run[3]]);
	}

	/** Dim end of the blink: hot red rim, dark red tail, pale pink core. */
	private static final Color[] RED = { new Color(255, 50, 70),
			new Color(150, 15, 40), new Color(255, 210, 215) };
	/** Bright end of the blink: yellow rim, orange tail, white core. */
	private static final Color[] FLASH = { new Color(255, 235, 90),
			new Color(240, 120, 30), Color.WHITE };
	/** Frames for one blink, red to bright and back. */
	private static final int BLINK_FRAMES = 16;
	/**
	 * Colors for each frame of the blink, worked out once. The bullet
	 * pulses between red and bright yellow so it stands out on any
	 * background; each bullet starts at red when fired.
	 */
	private static final Color[][] PALETTES = new Color[BLINK_FRAMES][];
	static {
		for (int frame = 0; frame < BLINK_FRAMES; frame++) {
			double half = BLINK_FRAMES / 2.0;
			double amount = frame < half ? frame / half
					: (BLINK_FRAMES - frame) / half;
			PALETTES[frame] = new Color[RED.length];
			for (int i = 0; i < RED.length; i++)
				PALETTES[frame][i] = mix(RED[i], FLASH[i], amount);
		}
	}

	private static Color mix(final Color a, final Color b, final double amount) {
		return new Color(
				(int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * amount),
				(int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * amount),
				(int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * amount));
	}
	/** Index in a palette. */
	private static final int RIM = 0;
	private static final int TAIL = 1;
	private static final int CORE = 2;

	/** Half the length of the pellet's straight middle part, in pixels. */
	private static final double BODY_HALF_LENGTH = 3;
	/** Half the thickness of the pellet; its ends are rounded by it. */
	private static final double BODY_RADIUS = 2;
	/** Pixels behind this point (along the flight line) are tail colored. */
	private static final double TAIL_START = -3.5;
	/** The core runs between these points along the flight line. */
	private static final double CORE_BACK = -1;
	private static final double CORE_FRONT = 2.5;
	/** Half the thickness of the core. */
	private static final double CORE_RADIUS = 1;
	/** Shapes reach this far from the center in every direction. */
	private static final int SHAPE_REACH = 6;

	/** Shapes already worked out, by direction in whole degrees. */
	private static final Map<Integer, int[][]> SHAPES =
			new ConcurrentHashMap<Integer, int[][]>();

	/** This bullet's pixels as horizontal runs: {dx, dy, length, color}. */
	private final int[][] shape;

	/** @return The pellet's pixels for a direction, shared by all bullets. */
	private static int[][] shapeFor(final double directionX,
			final double directionY) {
		int degrees = (int) Math.round(Math.toDegrees(
				Math.atan2(directionY, directionX)));
		return SHAPES.computeIfAbsent(Math.floorMod(degrees, 360),
				EnemyBullet::buildShape);
	}

	/** Works out which pixels around the center the pellet covers. */
	private static int[][] buildShape(final int degrees) {
		double unitX = Math.cos(Math.toRadians(degrees));
		double unitY = Math.sin(Math.toRadians(degrees));
		List<int[]> runs = new ArrayList<int[]>();
		for (int dy = -SHAPE_REACH; dy < SHAPE_REACH; dy++) {
			int start = 0;
			int color = -1;
			for (int dx = -SHAPE_REACH; dx <= SHAPE_REACH; dx++) {
				int here = dx < SHAPE_REACH
						? colorAt(dx + 0.5, dy + 0.5, unitX, unitY) : -1;
				if (here == color)
					continue;
				if (color >= 0)
					runs.add(new int[] { start, dy, dx - start, color });
				start = dx;
				color = here;
			}
		}
		return runs.toArray(new int[0][]);
	}

	/** @return Color index of the pixel centered at (px, py), or -1 if empty. */
	private static int colorAt(final double px, final double py,
			final double unitX, final double unitY) {
		double along = px * unitX + py * unitY;
		double across = py * unitX - px * unitY;
		if (distanceToLine(along, across, -BODY_HALF_LENGTH, BODY_HALF_LENGTH)
				> BODY_RADIUS)
			return -1;
		if (distanceToLine(along, across, CORE_BACK, CORE_FRONT) < CORE_RADIUS)
			return CORE;
		return along < TAIL_START ? TAIL : RIM;
	}

	/** @return Distance from a point to the flight line between two points on it. */
	private static double distanceToLine(final double along,
			final double across, final double from, final double to) {
		double nearest = Math.max(from, Math.min(to, along));
		return Math.hypot(along - nearest, across);
	}

	/**
	 * @param width  Screen width.
	 * @param height Screen height.
	 * @param top    Top of the play area.
	 * @return True once the bullet has left the play area.
	 */
	public boolean isOutside(final int width, final int height, final int top) {
		return this.y + this.height < top || this.y > height
				|| this.x + this.width < 0 || this.x > width;
	}

	/**
	 * Tests the pellet's drawn pixels against a box, so a diagonal shot
	 * hits only where it is actually drawn, not the empty corners of its
	 * box.
	 */
	@Override
	public boolean touchesBox(final double boxX, final double boxY,
			final double boxWidth, final double boxHeight) {
		int centerX = (int) Math.round(this.x + this.width / 2.0);
		int centerY = (int) Math.round(this.y + this.height / 2.0);
		for (int[] run : this.shape)
			if (Hit.boxes(centerX + run[0], centerY + run[1], run[2], 1,
					boxX, boxY, boxWidth, boxHeight))
				return true;
		return false;
	}

	/** @return Horizontal speed, pixels per frame. */
	public double getVelocityX() {
		return this.velocityX;
	}

	/** @return Vertical speed, pixels per frame. */
	public double getVelocityY() {
		return this.velocityY;
	}
}
