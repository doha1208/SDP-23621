import engine.Core;
import entity.enemy.Enemy;
import entity.enemy.EnemyManager;
import entity.enemy.EnemyType;
import entity.enemy.MovePattern;
import entity.enemy.SpawnRequest;

/**
 * Taking a second freeze while one runs only restarts its time; it must
 * still hold the enemies that came in after the first one. Runs headless.
 */
public final class FreezeRefreshTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Enemy spawn(EnemyManager manager) {
        return manager.spawn(SpawnRequest.of(EnemyType.NORMAL, MovePattern.STRAIGHT_DOWN), 224, 200).get(0);
    }

    private static boolean moves(EnemyManager manager, Enemy enemy) {
        int x = enemy.getPositionX(), y = enemy.getPositionY();
        for (int i = 0; i < 10; i++) manager.updateEnemies(true, 224, 480);
        return enemy.getPositionX() != x || enemy.getPositionY() != y;
    }

    public static void main(String[] args) {
        Core.getLogger().setUseParentHandlers(false);
        EnemyManager manager = new EnemyManager(448, 520, 40);
        Enemy first = spawn(manager);
        manager.updateEnemies(true, 224, 480); // the first freeze begins
        check(!moves(manager, first), "Enemy present when the freeze began is held");

        Enemy late = spawn(manager);
        check(moves(manager, late), "Enemy that came in during the freeze still moves");

        manager.holdAllForFreeze(); // a second freeze is taken while the first runs
        check(!moves(manager, late), "Second freeze holds the enemy that came in late");
        check(!moves(manager, first), "Second freeze keeps holding the first enemy");

        int y = late.getPositionY(); // the freeze ends
        for (int i = 0; i < 10; i++) manager.updateEnemies(false, 224, 480);
        check(late.getPositionY() != y, "Enemies move again once the freeze ends");

        System.out.println("FreezeRefreshTest: " + checks + " checks passed");
    }
}
