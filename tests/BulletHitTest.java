import engine.Core;
import entity.Bullet;
import entity.Hit;
import entity.enemy.EnemyBullet;

/**
 * Bullets hit by the shape they are drawn in (Team Entities): a diagonal
 * bullet no longer hits with the empty corners of its box, and a turned
 * player bullet hits where it sticks out of its upright box. Runs headless.
 */
public final class BulletHitTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Core.getLogger().setUseParentHandlers(false);
        int boxX = 200, boxY = 200, boxW = 26, boxH = 16;

        // Enemy pellet flying diagonally, swept around a ship-sized box.
        int cornerOnly = 0, missedByBox = 0;
        for (int cx = 180; cx < 250; cx++)
            for (int cy = 180; cy < 240; cy++) {
                EnemyBullet pellet = new EnemyBullet(cx, cy, 2, 2);
                boolean box = Hit.boxes(pellet.getPositionX(), pellet.getPositionY(),
                        pellet.getWidth(), pellet.getHeight(), boxX, boxY, boxW, boxH);
                boolean drawn = pellet.touchesBox(boxX, boxY, boxW, boxH);
                if (box && !drawn) cornerOnly++;
                if (drawn && !box) missedByBox++;
            }
        check(cornerOnly > 0, "Some diagonal pellets only touched with their empty box corners");
        check(missedByBox == 0, "The drawn pellet never reaches outside its own box");

        // A pellet flying straight down still hits head on.
        EnemyBullet straight = new EnemyBullet(boxX + boxW / 2.0, boxY - 2, 0, 3);
        check(straight.touchesBox(boxX, boxY, boxW, boxH), "A straight pellet still hits the box");

        // A player bullet turned 45 degrees sticks out past its upright box.
        int outside = 0, upright = 0;
        for (int ex = 160; ex < 260; ex++)
            for (int ey = 160; ey < 260; ey++) {
                Bullet bullet = new Bullet(200, 200, -6, 6, 10);
                bullet.setPlayerShot(true);
                bullet.setSpeedX(6);
                boolean box = Hit.boxes(bullet.getPositionX(), bullet.getPositionY(),
                        bullet.getWidth(), bullet.getHeight(), ex, ey, 24, 16);
                if (bullet.touchesBox(ex, ey, 24, 16) && !box) outside++;
                Bullet up = new Bullet(200, 200, -6, 6, 10);
                up.setPlayerShot(true);
                boolean upBox = Hit.boxes(up.getPositionX(), up.getPositionY(),
                        up.getWidth(), up.getHeight(), ex, ey, 24, 16);
                if (up.touchesBox(ex, ey, 24, 16) != upBox) upright++;
            }
        check(outside > 0, "A turned bullet hits where it sticks out of its upright box");
        check(upright == 0, "A straight bullet hits exactly as its box did before");

        System.out.println("BulletHitTest: " + checks + " checks passed");
    }
}
