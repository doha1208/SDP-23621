package entity;

/**
 * Fractional damage helpers (Team Entities). The bullet power item makes
 * player bullets hit a little harder than 1, so enemies and bosses keep
 * their health as a decimal; health bars and counters still show whole
 * hits.
 */
public final class Damage {

	/** Health this close to zero counts as zero, so 3 x 1/3 still kills. */
	private static final double EPSILON = 1e-6;

	private Damage() {
	}

	/**
	 * @param hitter What hit: a player bullet, or anything else.
	 * @return Damage it deals: the bullet's own damage, otherwise 1.
	 */
	public static double of(final Entity hitter) {
		return hitter instanceof Bullet ? ((Bullet) hitter).getDamage() : 1;
	}

	/**
	 * @param health Health before the hit.
	 * @param damage Damage taken.
	 * @return Health after the hit, never below zero.
	 */
	public static double apply(final double health, final double damage) {
		double left = health - Math.max(0, damage);
		return left <= EPSILON ? 0 : left;
	}

	/**
	 * @param health Exact health.
	 * @return Health as whole hits left, rounded up (0.2 left still shows 1).
	 */
	public static int whole(final double health) {
		return health <= EPSILON ? 0 : (int) Math.ceil(health - EPSILON);
	}
}
