import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.*;
import javax.imageio.ImageIO;
import engine.*;
import screen.Screen;

/** Raster checks use the actual game font, HUD renderer and item artwork. */
public final class HudLayoutPreviewTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++; if (!ok) throw new AssertionError(message);
    }
    private static Field field(String name) throws Exception {
        Field f = DrawManager.class.getDeclaredField(name); f.setAccessible(true); return f;
    }
    private static Rectangle bounds(BufferedImage image, Color color, int left, int right, int top, int bottom) {
        Rectangle box = null;
        for (int y = top; y < bottom; y++) for (int x = left; x < right; x++)
            if (image.getRGB(x, y) == color.getRGB()) {
                if (box == null) box = new Rectangle(x, y, 1, 1); else box.add(new Rectangle(x, y, 1, 1));
            }
        if (box == null) throw new AssertionError("Missing pixels for " + color);
        return box;
    }
    private static void aligned(Rectangle a, Rectangle b, String label) {
        check(Math.abs(a.getCenterY() - b.getCenterY()) <= 0.5, label + " is centered");
    }
    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        DrawManager dm = Core.getDrawManager(); Screen screen = new Screen(448, 520, 60);
        BufferedImage sheet = new BufferedImage(1344, 3 * 246, BufferedImage.TYPE_INT_RGB);
        Graphics2D out = sheet.createGraphics();
        for (int row = 0; row < 3; row++) {
            BufferedImage image = new BufferedImage(448, 90, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics(); field("backBufferGraphics").set(null, g);
            for (String suffix : new String[]{"Regular", "Big", "Selected"}) {
                Font font = (Font) field("font" + suffix).get(null);
                field("font" + suffix + "Metrics").set(null, g.getFontMetrics(font));
            }
            int lives = new int[]{3, 1, 5}[row], score = new int[]{1250, 0, 1234567}[row];
            dm.drawGameplayHud(screen, lives, score, "LEVEL", Integer.toString(row + 1),
                    new int[]{123, 0, 999999}[row], new int[]{12, 0, 99999}[row],
                    null, new HudGainEffect(Color.YELLOW), false);
            dm.drawHorizontalLine(screen, GameplayHud.SEPARATOR_Y);
            Rectangle label = bounds(image, Color.WHITE, 20, 65, 0, 28);
            Rectangle heart = bounds(image, Color.RED, 70, 190, 0, 28);
            Rectangle coin = bounds(image, Color.YELLOW, 0, 448, 28, 56);
            Rectangle diamond = bounds(image, Color.CYAN, 0, 448, 28, 56);
            Rectangle coinText = bounds(image, Color.WHITE, coin.x + coin.width + 2,
                    diamond.x - 2, 28, 56);
            Rectangle diamondText = bounds(image, Color.WHITE, diamond.x + diamond.width + 2, 448, 28, 56);
            aligned(label, heart, "Heart"); aligned(coin, coinText, "Coin"); aligned(diamond, diamondText, "Diamond");
            Rectangle coinGroup = coin.union(coinText);
            Rectangle diamondGroup = diamond.union(diamondText);
            check(Math.abs((coinGroup.getCenterX() + diamondGroup.getCenterX()) / 2 - 224) <= 2,
                    "Currency groups mirror around the level");
            check(coin.y > label.y + label.height + 8, "Space between the two HUD rows");
            check(diamond.y + diamond.height < GameplayHud.SEPARATOR_Y - 8, "Space above separator");
            g.setColor(new Color(8, 14, 24)); g.fillRect(0, 59, 448, 18);
            out.drawImage(image.getSubimage(0, 0, 448, 82), 0, row * 246, 1344, 246, null);
            g.dispose();
        }
        out.dispose();
        if (args.length > 0) ImageIO.write(sheet, "png", Path.of(args[0]).toFile());
        System.out.println("HudLayoutPreviewTest: " + checks + " checks passed");
    }
}
