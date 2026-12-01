import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JPanel;

import engine.CheatMode;
import engine.Core;
import engine.CurrencyManager;
import engine.DiamondManager;
import engine.GameSettings;
import engine.GameState;
import engine.soundEngine.SoundManager;
import item.ItemSystem;
import screen.GameScreen;

/**
 * Demo cheats inside a real GameScreen (Team Entities): ~ turns cheat mode
 * on and off, and only while it is on do F1 (clear the stage), F2
 * (invincible), F3 (max upgrades) and F4 (gold and diamonds) work. Run from
 * the project root, headless.
 */
public final class CheatModeTest {
    private static final JPanel SOURCE = new JPanel();
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Object get(Object target, String name) throws Exception {
        return field(target.getClass(), name).get(target);
    }

    private static void call(Object target, String name) throws Exception {
        Method m = target.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        m.invoke(target);
    }

    /** Presses and lets go of a key, reading the cheat keys in between. */
    private static void tap(GameScreen game, int keyCode) throws Exception {
        KeyEvent down = new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode,
                KeyEvent.CHAR_UNDEFINED);
        KeyEvent up = new KeyEvent(SOURCE, KeyEvent.KEY_RELEASED, 0, 0, keyCode,
                KeyEvent.CHAR_UNDEFINED);
        Core.getInputManager().keyPressed(down);
        call(game, "handleCheats");
        call(game, "handleCheats"); // held: acts only once
        Core.getInputManager().keyReleased(up);
        call(game, "handleCheats");
    }

    /** A stage ready to play, past its start banner. */
    private static GameScreen stage(int level) throws Exception {
        GameSettings settings = (GameSettings) field(Core.class, "SETTINGS_LEVEL_" + level).get(null);
        GameScreen game = new GameScreen(new GameState(level, 0, 3, 0, 0, 0), settings, false,
                448, 520, 60);
        game.initialize();
        field(screen.Screen.class, "inputDelay").set(game, Core.getCooldown(0));
        return game;
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        SoundManager.getInstance().setMuted(true);
        CheatMode.reset();
        GameScreen game = stage(6);

        // Off: the F keys do nothing, and the run counts as clean.
        tap(game, KeyEvent.VK_F2);
        tap(game, KeyEvent.VK_F1);
        check(!CheatMode.isEnabled() && !CheatMode.isInvincible(), "F keys do nothing while off");
        check(!(Boolean) get(game, "cheatSkip"), "F1 does not clear the stage while off");
        check(!CheatMode.usedThisRun(), "Keys pressed while off do not count as cheating");
        tap(game, KeyEvent.VK_DEAD_GRAVE);
        check(CheatMode.isEnabled(), "The dead-key code of the same key also toggles");
        tap(game, KeyEvent.VK_DEAD_GRAVE);
        check(!CheatMode.isEnabled() && !CheatMode.usedThisRun(),
                "Only turning cheat mode on and off does not count as cheating");

        // ~ turns it on; F2 makes the ship take no hits.
        tap(game, KeyEvent.VK_BACK_QUOTE);
        check(CheatMode.isEnabled(), "~ turns cheat mode on");
        tap(game, KeyEvent.VK_F2);
        check(CheatMode.isInvincible(), "F2 turns invincibility on");
        check(CheatMode.usedThisRun(), "A cheat key marks the run");
        CheatMode.newRun();
        check(CheatMode.usedThisRun(), "A new run that starts invincible is still a cheated run");
        int lives = (Integer) get(game, "lives");
        call(game, "hitPlayer");
        check((Integer) get(game, "lives") == lives, "No life lost while invincible");
        tap(game, KeyEvent.VK_F2);
        check(!CheatMode.isInvincible(), "F2 again turns invincibility off");
        call(game, "hitPlayer");
        check((Integer) get(game, "lives") == lives - 1, "Hits count again");

        // F3: both run upgrades at their most stacks.
        ItemSystem items = (ItemSystem) get(game, "items");
        tap(game, KeyEvent.VK_F3);
        check(items.spreadCount() == 6, "F3 maxes spread, got " + items.spreadCount());
        check(Math.abs(items.bulletDamage() - 2.2) < 1e-9,
                "F3 maxes bullet power, damage " + items.bulletDamage());
        check(items.bulletPowerShare() == 1, "Bullet power is full");

        // F4: +1000 gold and +100 diamonds (taken back after the check).
        int coins = CurrencyManager.getInstance().getCoins();
        int diamonds = DiamondManager.getInstance().getDiamonds();
        try {
            tap(game, KeyEvent.VK_F4);
            check(CurrencyManager.getInstance().getCoins() == coins + 1000, "F4 adds 1000 gold");
            check(DiamondManager.getInstance().getDiamonds() == diamonds + 100, "F4 adds 100 diamonds");
        } finally {
            // The balances are saved at once; always give the test money back.
            CurrencyManager.getInstance().trySpend(
                    CurrencyManager.getInstance().getCoins() - coins);
            DiamondManager.getInstance().trySpend(
                    DiamondManager.getInstance().getDiamonds() - diamonds);
        }

        // F1: the stage clears on the next frame.
        tap(game, KeyEvent.VK_F1);
        call(game, "updateState");
        check((Boolean) get(game, "levelFinished"), "F1 clears a normal stage");

        // F1 on a boss stage: cleared, and the boss leaves.
        GameScreen boss = stage(5);
        check(get(boss, "boss") != null, "Stage 5 has a boss");
        tap(boss, KeyEvent.VK_F1);
        call(boss, "updateState");
        check((Boolean) get(boss, "levelFinished"), "F1 clears a boss stage");
        check(get(boss, "boss") == null, "The boss leaves");
        call(boss, "updateState"); // no boss, no level director: still fine

        // F5: on to the next boss stage (5 from 1-4, 10 from 5-9), none after 10.
        check(CheatMode.nextBossStage(1) == 5 && CheatMode.nextBossStage(4) == 5,
                "Stages 1-4 go on to 5");
        check(CheatMode.nextBossStage(5) == 10 && CheatMode.nextBossStage(9) == 10,
                "Stages 5-9 go on to 10");
        check(CheatMode.nextBossStage(10) < 0, "No boss stage after 10");
        GameScreen early = stage(2);
        tap(early, KeyEvent.VK_F5);
        call(early, "updateState");
        check((Boolean) get(early, "levelFinished"), "F5 clears the stage");
        check(early.getGameState().getLevel() + 1 == 5, "F5 on stage 2 goes on to stage 5");
        GameScreen mid = stage(6);
        tap(mid, KeyEvent.VK_F5);
        check(mid.getGameState().getLevel() + 1 == 10, "F5 on stage 6 goes on to stage 10");
        GameScreen last = stage(10);
        tap(last, KeyEvent.VK_F5);
        check(!(Boolean) get(last, "cheatSkip"), "F5 does nothing on stage 10");
        check(last.getGameState().getLevel() == 10, "Stage 10 keeps its own level");

        CheatMode.newRun();
        check(!CheatMode.usedThisRun(), "A new run starts clean");

        // ~ again turns it all off.
        tap(game, KeyEvent.VK_F2);
        tap(game, KeyEvent.VK_BACK_QUOTE);
        check(!CheatMode.isEnabled() && !CheatMode.isInvincible(), "~ again turns everything off");

        System.out.println("CheatModeTest: " + checks + " checks passed");
    }
}
