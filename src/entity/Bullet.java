package entity;

import java.awt.Color;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import engine.DrawManager.SpriteType;

/**
 * Implements a bullet that moves vertically up or down, optionally drifting
 * sideways (used by aimed boss attacks).
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 * 
 */
public class Bullet extends Entity implements Hit.Shaped {
	/** Dimensions of an ordinary player or enemy bullet. */
	public static final int DEFAULT_WIDTH = 6;
	public static final int DEFAULT_HEIGHT = 10;

	/**
	 * Speed of the bullet, positive or negative depending on direction -
	 * positive is down.
	 */
	private int speed;
	/** Horizontal speed of the bullet, positive is right. Usually zero. */
	private int speedX;
	/** Extra enemies this bullet may pass through (pierce item, Team CS). */
	private int pierce;
	/** Damage per hit; 1 plus the bullet power bonus (Team Entities). */
	private double damage = 1;
	/** Bullet power stacks as a share of the most, 0 to 1; tints it blue. */
	private double power;
	/**
	 * Whether the bullet goes on through every enemy it overlaps, like the
	 * big-bullet ship's shots (Team CS). Set per ship, not by bullet size.
	 */
	private boolean piercing;
	/** Enemies this bullet has already hit, so it hits each one only once. */
	private final Set<Object> hitTargets = Collections
			.newSetFromMap(new IdentityHashMap<Object, Boolean>());
	/** Whether registerHit counted a new enemy since the last piercesThrough. */
	private boolean hitThisFrame;
	/**
	 * Fired by the player even when it flies down, like the spread item's
	 * back shot (Team Entities). Upward bullets are always the player's.
	 */
	private boolean playerShot;

	/**
	 * Constructor, establishes the bullet's properties.
	 * 
	 * @param positionX
	 *            Initial position of the bullet in the X axis.
	 * @param positionY
	 *            Initial position of the bullet in the Y axis.
	 * @param speed
	 *            Speed of the bullet, positive or negative depending on
	 *            direction - positive is down.
	 */
    public Bullet(final int positionX, final int positionY, final int speed) {
        this(positionX, positionY, speed, DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    /**
     * Constructor, establishes the bullet's properties with custom size.
     *
     * @param positionX
     *            Initial position of the bullet in the X axis.
     * @param positionY
     *            Initial position of the bullet in the Y axis.
     * @param speed
     *            Speed of the bullet.
     * @param width
     *            Width of the bullet.
     * @param height
     *            Height of the bullet.
     */
    public Bullet(final int positionX, final int positionY, final int speed, final int width, final int height) {
        super(positionX, positionY, width, height, Color.WHITE);

        this.speed = speed;
        setSprite();
    }

	/**
	 * Sets correct sprite for the bullet, based on speed.
	 */
	public final void setSprite() {
		if (speed < 0 || this.playerShot)
			this.spriteType = SpriteType.Bullet;
		else
			this.spriteType = SpriteType.EnemyBullet;
	}

	/**
	 * Updates the bullet's position.
	 */
	public final void update() {
		this.positionX += this.speedX;
		this.positionY += this.speed;
	}

	/**
	 * Setter of the speed of the bullet.
	 * 
	 * @param speed
	 *            New speed of the bullet.
	 */
	public final void setSpeed(final int speed) {
		this.speed = speed;
	}

	/**
	 * Getter for the speed of the bullet.
	 * 
	 * @return Speed of the bullet.
	 */
	public final int getSpeed() {
		return this.speed;
	}

	/**
	 * Setter of the horizontal speed of the bullet.
	 *
	 * @param speedX
	 *            New horizontal speed of the bullet, positive is right.
	 */
	public final void setSpeedX(final int speedX) {
		this.speedX = speedX;
	}

	/**
	 * Getter for the horizontal speed of the bullet.
	 *
	 * @return Horizontal speed of the bullet.
	 */
	public final int getSpeedX() {
		return this.speedX;
	}

	/**
	 * Sets how many extra enemies the bullet may pass through (Team CS -
	 * pierce item). 0 means it stops at the first enemy, as before.
	 *
	 * @param pierce
	 *            Extra enemies, 0 or more.
	 */
	public final void setPierce(final int pierce) {
		this.pierce = Math.max(0, pierce);
	}

	/**
	 * @param piercing
	 *            True if the bullet goes on through every enemy it overlaps.
	 */
	public final void setPiercing(final boolean piercing) {
		this.piercing = piercing;
	}

	/** @return True if the bullet goes on through every enemy it overlaps. */
	public final boolean isPiercing() {
		return this.piercing;
	}

	/** @return Extra enemies the bullet may pass through. */
	public final int getPierce() {
		return this.pierce;
	}

	/**
	 * Sets the damage each hit deals (Team Entities - bullet power).
	 *
	 * @param damage
	 *            Damage per hit; values below 1 count as 1.
	 */
	public final void setDamage(final double damage) {
		this.damage = Math.max(1, damage);
	}

	/** @return Damage each hit deals, 1 or more. */
	public final double getDamage() {
		return this.damage;
	}

	/**
	 * Sets how far the bullet power item has gone (Team Entities), so the
	 * bullet can be drawn bluer as it gets stronger.
	 *
	 * @param power
	 *            Stacks as a share of the most, 0 to 1.
	 */
	public final void setPower(final double power) {
		this.power = Math.max(0, Math.min(1, power));
	}

	/**
	 * Tests the bullet as drawn (Team Entities): its rectangle turned to
	 * where it flies, so diagonal shots hit what they look like they hit.
	 */
	@Override
	public boolean touchesBox(final double x, final double y,
			final double boxWidth, final double boxHeight) {
		return Hit.turnedBox(this.positionX + this.width / 2.0,
				this.positionY + this.height / 2.0, this.speedX, this.speed,
				this.width / 2.0, this.height / 2.0, x, y, boxWidth, boxHeight);
	}

	/** @return Bullet power share, 0 (none) to 1 (full). */
	public final double getPower() {
		return this.power;
	}

	/**
	 * Records a hit on an enemy (Team CS - pierce item). A piercing bullet
	 * keeps overlapping the enemy it went through for a few frames, so the
	 * same enemy is never hit twice.
	 *
	 * @param target
	 *            Enemy the bullet collides with.
	 * @return True for a new hit; false when this bullet already hit it.
	 */
	public final boolean registerHit(final Object target) {
		if (!this.hitTargets.add(target))
			return false;
		this.hitThisFrame = true;
		return true;
	}

	/**
	 * Decides, once per frame, whether a bullet that collided keeps flying
	 * (Team CS - pierce item). Only enemy hits counted by registerHit can be
	 * pierced; anything else (boss, special ship, meteor, player) still
	 * consumes the bullet.
	 *
	 * @return True when the bullet passes through and must not be removed.
	 */
	public final boolean piercesThrough() {
		final boolean keep = this.hitThisFrame
				&& this.hitTargets.size() <= this.pierce;
		this.hitThisFrame = false;
		return keep;
	}

	/** Forgets pierce state, for a bullet reused from the pool. */
	final void resetHits() {
		this.pierce = 0;
		this.damage = 1;
		this.power = 0;
		this.piercing = false;
		this.hitTargets.clear();
		this.hitThisFrame = false;
		this.playerShot = false;
	}

	/**
	 * Marks a bullet as the player's whatever its direction (Team Entities):
	 * it hits enemies and never the player, and keeps the player's sprite.
	 *
	 * @param playerShot
	 *            True for a player bullet.
	 */
	public final void setPlayerShot(final boolean playerShot) {
		this.playerShot = playerShot;
		setSprite();
	}

	/**
	 * @return True for a player bullet: marked as one, or flying up.
	 */
	public final boolean isPlayerShot() {
		return this.playerShot || this.speed < 0;
	}
}
