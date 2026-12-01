package engine;

import java.awt.event.KeyEvent;

/**
 * Demo cheats (Team Entities). The ~ key turns cheat mode on and off; while
 * it is on, F1 to F5 work in the game:
 * <ul>
 * <li>F1: clear the current stage at once.</li>
 * <li>F2: invincibility on/off.</li>
 * <li>F3: every run upgrade to its most stacks.</li>
 * <li>F4: 1000 gold and 100 diamonds.</li>
 * <li>F5: straight to the next boss stage (5 from stages 1-4, 10 from
 * stages 5-9).</li>
 * </ul>
 * The state lasts until the game closes, so it carries over from stage to
 * stage. Turning cheat mode off also turns invincibility off. A run in
 * which any cheat was used is kept out of the high scores and the run-end
 * achievements.
 */
public final class CheatMode {

	/**
	 * Keys that toggle cheat mode: the key left of 1, which reports a
	 * different code on some layouts (` / ~ on US and Korean, a dead key on
	 * many European ones, half/full width on Japanese).
	 */
	private static final int[] TOGGLE_KEYS = { KeyEvent.VK_BACK_QUOTE,
			KeyEvent.VK_DEAD_GRAVE, KeyEvent.VK_DEAD_TILDE,
			KeyEvent.VK_DEAD_CIRCUMFLEX, KeyEvent.VK_HALF_WIDTH,
			KeyEvent.VK_FULL_WIDTH };
	/** Clears the current stage. */
	public static final int NEXT_STAGE = KeyEvent.VK_F1;
	/** Toggles invincibility. */
	public static final int INVINCIBLE = KeyEvent.VK_F2;
	/** Maxes out the run upgrades. */
	public static final int MAX_UPGRADES = KeyEvent.VK_F3;
	/** Adds gold and diamonds. */
	public static final int MONEY = KeyEvent.VK_F4;
	/** Jumps to the next boss stage. */
	public static final int NEXT_BOSS = KeyEvent.VK_F5;

	/** Gold added by F4. */
	public static final int GOLD = 1000;
	/** Diamonds added by F4. */
	public static final int DIAMONDS = 100;

	/** Cheat keys watched for a fresh press. */
	private static final int[] KEYS = { NEXT_STAGE, INVINCIBLE,
			MAX_UPGRADES, MONEY, NEXT_BOSS };

	private static boolean enabled;
	private static boolean invincible;
	/** True once a cheat was used in this run. */
	private static boolean usedThisRun;
	/** Cheat key states from the last check, so holding a key acts once. */
	private static final boolean[] WAS_DOWN = new boolean[KEYS.length];
	/** Whether a toggle key was down at the last check. */
	private static boolean toggleWasDown;

	private CheatMode() {
	}

	/** @return True while cheat mode is on. */
	public static boolean isEnabled() {
		return enabled;
	}

	/** @return True while cheat mode and invincibility are both on. */
	public static boolean isInvincible() {
		return enabled && invincible;
	}

	/**
	 * Turns cheat mode on or off; off also turns invincibility off.
	 *
	 * @param on New state.
	 */
	public static void setEnabled(final boolean on) {
		enabled = on;
		if (!on)
			invincible = false;
	}

	/** Turns invincibility on or off; only while cheat mode is on. */
	public static void toggleInvincible() {
		if (enabled)
			invincible = !invincible;
	}

	/** Notes that a cheat changed this run. */
	public static void markUsed() {
		usedThisRun = true;
	}

	/**
	 * @return True if a cheat was used in this run, or invincibility is on;
	 *         such a run sets no high score and no run-end achievements.
	 */
	public static boolean usedThisRun() {
		return usedThisRun || isInvincible();
	}

	/** A new run starts: no cheat used in it yet. */
	public static void newRun() {
		usedThisRun = false;
	}

	/**
	 * Reads the cheat keys once a frame and handles the ~ toggle.
	 *
	 * @param input Keyboard state.
	 * @return The cheat key pressed this frame (F1 to F5) while cheat mode
	 *         is on, or -1 for none.
	 */
	public static int poll(final InputManager input) {
		boolean toggleDown = false;
		for (int key : TOGGLE_KEYS)
			toggleDown |= input.isKeyDown(key);
		if (toggleDown && !toggleWasDown)
			setEnabled(!enabled);
		toggleWasDown = toggleDown;

		int pressed = -1;
		for (int i = 0; i < KEYS.length; i++) {
			boolean down = input.isKeyDown(KEYS[i]);
			if (down && !WAS_DOWN[i] && enabled && pressed < 0)
				pressed = KEYS[i];
			WAS_DOWN[i] = down;
		}
		return pressed;
	}

	/**
	 * @param level Current stage.
	 * @return The next boss stage after it (5, then 10), or -1 from the
	 *         last boss stage on.
	 */
	public static int nextBossStage(final int level) {
		if (level < 5)
			return 5;
		if (level < 10)
			return 10;
		return -1;
	}

	/** Back to off, for tests. */
	public static void reset() {
		setEnabled(false);
		usedThisRun = false;
		toggleWasDown = false;
		for (int i = 0; i < WAS_DOWN.length; i++)
			WAS_DOWN[i] = false;
	}
}
