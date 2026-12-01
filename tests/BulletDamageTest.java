import engine.Core;
import entity.Bullet;
import entity.Damage;
import entity.enemy.Enemy;
import entity.enemy.EnemyManager;
import entity.enemy.EnemyType;
import entity.enemy.MovePattern;
import entity.enemy.SpawnRequest;

/** Bullet power damage: fractional hits add up on enemies (Team Entities). Runs headless. */
public final class BulletDamageTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Core.getLogger().setUseParentHandlers(false);
        Bullet plain = new Bullet(0, 0, -6, 6, 10);
        check(Damage.of(plain) == 1, "A bullet without the item deals 1");
        Bullet strong = new Bullet(0, 0, -6, 6, 10);
        strong.setDamage(1.48);
        check(Damage.of(strong) == 1.48, "Bullet power damage is kept on the bullet");
        strong.setDamage(0.5);
        check(Damage.of(strong) == 1, "Damage never drops below 1");

        check(Damage.apply(1, 1.0 / 3 * 3) == 0, "Thirds add up to a kill");
        check(Damage.whole(0.2) == 1 && Damage.whole(0) == 0, "Partial health still shows one hit");

        EnemyManager manager = new EnemyManager(448, 520, 40);
        Enemy tank = manager.spawn(SpawnRequest.of(EnemyType.TANK, MovePattern.STRAIGHT_DOWN), 224, 200).get(0);
        int health = tank.getHealth();
        int plainHits = 0;
        while (!tank.takeDamage(1)) plainHits++;
        Enemy tank2 = manager.spawn(SpawnRequest.of(EnemyType.TANK, MovePattern.STRAIGHT_DOWN), 224, 200).get(0);
        int strongHits = 0;
        while (!tank2.takeDamage(1.48)) strongHits++;
        check(plainHits + 1 == health, "Plain bullets take one hit per health");
        check(strongHits + 1 == (int) Math.ceil(health / 1.48 - 1e-9),
            "Stronger bullets need fewer hits: " + (strongHits + 1) + " of " + health);

        System.out.println("BulletDamageTest: " + checks + " checks passed (tank " + health + " hp: "
            + (plainHits + 1) + " plain hits, " + (strongHits + 1) + " at 1.48)");
    }
}
