package engine;

import java.awt.event.KeyEvent;

/**
 * Demo cheats (Team Entities). The ~ key turns cheat mode on and off; while
 * it is on, F1 to F4 work in the game:
 * <ul>
 * <li>F1: clear the current stage at once.</li>
 * <li>F2: invincibility on/off.</li>
 * <li>F3: every run upgrade to its most stacks.</li>
 * <li>F4: 1000 gold and 100 diamonds.</li>
 * <li>F5: straight to the next boss stage (5 from stages 1-4, 10 from
 * stages 5-9).</li>
 * </ul>
 * The state lasts until the game closes, so it carries over from stage to
 * stage. Turning cheat mode off also turns invincibility off.
 */
public final class CheatMode {

	/** Toggles cheat mode (the ` / ~ key). */
	public static final int TOGGLE = KeyEvent.VK_BACK_QUOTE;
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

	/** Keys watched for a fresh press. */
	private static final int[] KEYS = { TOGGLE, NEXT_STAGE, INVINCIBLE,
			MAX_UPGRADES, MONEY, NEXT_BOSS };

	private static boolean enabled;
	private static boolean invincible;
	/** Key states from the last check, so holding a key acts once. */
	private static final boolean[] WAS_DOWN = new boolean[KEYS.length];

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

	/**
	 * Reads the cheat keys once a frame and handles the ~ toggle.
	 *
	 * @param input Keyboard state.
	 * @return The cheat key pressed this frame (F1 to F4) while cheat mode
	 *         is on, or -1 for none.
	 */
	public static int poll(final InputManager input) {
		int pressed = -1;
		for (int i = 0; i < KEYS.length; i++) {
			boolean down = input.isKeyDown(KEYS[i]);
			if (down && !WAS_DOWN[i]) {
				if (KEYS[i] == TOGGLE)
					setEnabled(!enabled);
				else if (enabled && pressed < 0)
					pressed = KEYS[i];
			}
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
		for (int i = 0; i < WAS_DOWN.length; i++)
			WAS_DOWN[i] = false;
	}
}
