package entity;

/**
 * Hit tests that follow what is drawn (Team Entities).
 *
 * Most things are tested box against box. Bullets are drawn turned to
 * where they fly, though, so a box around a diagonal bullet covers empty
 * corners and misses the parts that stick out. A bullet therefore tests
 * its own drawn shape against the other thing's box.
 */
public final class Hit {

	private Hit() {
	}

	/** Something drawn as a bullet: it tests its drawn shape against a box. */
	public interface Shaped {
		/**
		 * @return True if the bullet as drawn reaches into the box from
		 *         (x, y), width by height.
		 */
		boolean touchesBox(double x, double y, double width, double height);
	}

	/**
	 * @return True if the two touch: drawn shape against box when one is a
	 *         bullet, box against box otherwise.
	 */
	public static boolean touches(final Entity a, final Entity b) {
		if (a instanceof Shaped && !(b instanceof Shaped))
			return ((Shaped) a).touchesBox(b.getPositionX(), b.getPositionY(),
					b.getWidth(), b.getHeight());
		if (b instanceof Shaped && !(a instanceof Shaped))
			return ((Shaped) b).touchesBox(a.getPositionX(), a.getPositionY(),
					a.getWidth(), a.getHeight());
		return boxes(a.getPositionX(), a.getPositionY(), a.getWidth(),
				a.getHeight(), b.getPositionX(), b.getPositionY(),
				b.getWidth(), b.getHeight());
	}

	/**
	 * @return True if the entity touches the box: by its drawn shape when it
	 *         is a bullet, by its own box otherwise.
	 */
	public static boolean touches(final double x, final double y,
			final double width, final double height, final Entity entity) {
		if (entity instanceof Shaped)
			return ((Shaped) entity).touchesBox(x, y, width, height);
		return boxes(x, y, width, height, entity.getPositionX(),
				entity.getPositionY(), entity.getWidth(), entity.getHeight());
	}

	/** @return True if two boxes overlap (touching edges do not count). */
	public static boolean boxes(final double ax, final double ay,
			final double aw, final double ah, final double bx,
			final double by, final double bw, final double bh) {
		return ax < bx + bw && bx < ax + aw && ay < by + bh && by < ay + ah;
	}

	/**
	 * A rectangle turned about its center against an upright box, by the
	 * separating axis test: they overlap unless some edge direction of
	 * either one splits them apart.
	 *
	 * @param centerX   Center of the turned rectangle.
	 * @param centerY   Center of the turned rectangle.
	 * @param dirX      Direction its length points (any length; zero = up).
	 * @param dirY      Direction its length points.
	 * @param halfWidth Half its width (across the direction).
	 * @param halfLength Half its length (along the direction).
	 * @return True if they overlap.
	 */
	public static boolean turnedBox(final double centerX, final double centerY,
			final double dirX, final double dirY, final double halfWidth,
			final double halfLength, final double x, final double y,
			final double width, final double height) {
		double length = Math.hypot(dirX, dirY);
		double ux = length > 0 ? dirX / length : 0;
		double uy = length > 0 ? dirY / length : -1;
		// Its normal, across the flight.
		double vx = -uy, vy = ux;
		double boxCenterX = x + width / 2, boxCenterY = y + height / 2;
		double dx = boxCenterX - centerX, dy = boxCenterY - centerY;
		double boxHalfW = width / 2, boxHalfH = height / 2;
		// Turned rectangle's reach along x and y.
		double reachX = Math.abs(ux) * halfLength + Math.abs(vx) * halfWidth;
		double reachY = Math.abs(uy) * halfLength + Math.abs(vy) * halfWidth;
		if (Math.abs(dx) >= boxHalfW + reachX
				|| Math.abs(dy) >= boxHalfH + reachY)
			return false;
		// The box's reach along the rectangle's own two directions.
		double alongU = Math.abs(ux) * boxHalfW + Math.abs(uy) * boxHalfH;
		double alongV = Math.abs(vx) * boxHalfW + Math.abs(vy) * boxHalfH;
		return Math.abs(dx * ux + dy * uy) < halfLength + alongU
				&& Math.abs(dx * vx + dy * vy) < halfWidth + alongV;
	}
}
