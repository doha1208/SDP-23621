package engine;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import item.ItemAPI;
import item.ItemArtwork;
import item.ItemSystem;

/** Visual layout of the gameplay header; no game or economy state is changed. */
public final class GameplayHud {
    public static final int SEPARATOR_Y = 56;
    public static final int ITEM_OFFSET_Y = SEPARATOR_Y - 39;
    private static final int LABEL_BASELINE = 21;
    private static final int CURRENCY_BASELINE = 43;
    private static final int HEART_START_X = 70;
    private static final int HEART_SPACING = 20;
    private final Font font;
    private final Font levelFont;
    private final BufferedImage heart;
    private final double heartCenter;

    public GameplayHud(Font font) {
        this.font = font;
        this.levelFont = font.deriveFont(16f);
        this.heart = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = heart.createGraphics();
        g.scale(18.0 / 22, 18.0 / 22);
        ItemArtwork.drawIcon(g, ItemAPI.EffectKind.LIFE, 0, 0, 22);
        g.dispose();
        heartCenter = visibleCenter(heart, ItemSystem.colorOf(ItemAPI.EffectKind.LIFE));
    }

    /** Draw after the score, before the lower item strip. */
    public void draw(Graphics2D target, int width, int lives, int score,
            String levelLabel, String levelValue, int coins, int diamonds, HudGainEffect goldGain) {
        Graphics2D g = (Graphics2D) target.create();
        try {
            g.setFont(font); g.setColor(Color.WHITE);
            g.drawString("LIVES", 20, LABEL_BASELINE);
            double labelCenter = textCenter(g, font, "LIVES", LABEL_BASELINE);
            int heartTop = (int) Math.round(labelCenter - heartCenter);
            for (int i = 0; i < lives; i++)
                g.drawImage(heart, HEART_START_X + i * HEART_SPACING, heartTop, null);

            int labelWidth = g.getFontMetrics(levelFont).stringWidth(levelLabel);
            int levelWidth = labelWidth + (levelValue.isEmpty() ? 0
                    : 6 + g.getFontMetrics(levelFont).stringWidth(levelValue));
            int levelLeft = (width - levelWidth) / 2;
            int baseline = (int) Math.round(labelCenter - textCenter(g, levelFont, levelLabel, 0));
            g.setFont(levelFont); g.setColor(Color.WHITE);
            g.drawString(levelLabel, levelLeft, baseline);
            if (!levelValue.isEmpty()) {
                g.setColor(Color.GREEN); g.drawString(levelValue, levelLeft + labelWidth + 6, baseline);
            }

            g.setFont(font);
            // Keep the approved three-heart layout stable, allowing additional lives to extend it.
            int livesRight = HEART_START_X + (Math.max(3, lives) - 1) * HEART_SPACING + 18;
            int coinCenter = (livesRight + levelLeft) / 2;
            int scoreLeft = width - 8 - g.getFontMetrics().stringWidth(Integer.toString(score))
                    - 8 - g.getFontMetrics().stringWidth("SCORE");
            int diamondCenter = (levelLeft + levelWidth + scoreLeft) / 2;
            drawCurrency(g, coinCenter, coins, false, goldGain);
            drawCurrency(g, diamondCenter, diamonds, true, null);
        } finally { g.dispose(); }
    }

    private void drawCurrency(Graphics2D g, int centerX, int amount, boolean diamond, HudGainEffect gain) {
        g.setFont(font);
        String text = Integer.toString(amount);
        int textWidth = g.getFontMetrics(font).stringWidth(text);
        int left = centerX - (14 + textWidth) / 2;
        double numberCenter = textCenter(g, font, text, CURRENCY_BASELINE);
        // Both ten-pixel shapes have visible pixel bounds y=1..9 (centre 5).
        int iconTop = (int) Math.round(numberCenter - 5);
        long now = System.currentTimeMillis();
        double pulse = gain == null ? 0 : gain.pulse(now);
        int grow = (int) Math.round(2 * pulse);
        g.setColor(diamond ? Color.CYAN : new Color(255, 255, (int) Math.round(255 * pulse * 0.7)));
        if (diamond)
            g.fillPolygon(new int[]{left + 5, left + 10, left + 5, left},
                    new int[]{iconTop, iconTop + 5, iconTop + 10, iconTop + 5}, 4);
        else
            g.fillOval(left - grow, iconTop - grow, 10 + 2 * grow, 10 + 2 * grow);
        g.setColor(diamond ? Color.WHITE : new Color(255, 255, (int) Math.round(255 * (1 - pulse))));
        g.drawString(text, left + 14, CURRENCY_BASELINE);
        if (gain != null)
            gain.draw(g, font, left + 14 + textWidth + 5, false, CURRENCY_BASELINE, now);
    }

    private static double textCenter(Graphics2D g, Font font, String text, int baseline) {
        Rectangle bounds = font.createGlyphVector(g.getFontRenderContext(), text)
                .getPixelBounds(null, 0, baseline);
        return bounds.y + (bounds.height - 1) / 2.0;
    }

    private static double visibleCenter(BufferedImage image, Color color) {
        int top = image.getHeight(), bottom = -1;
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                if (image.getRGB(x, y) == color.getRGB()) {
                    top = Math.min(top, y); bottom = Math.max(bottom, y);
                }
        if (bottom < 0) throw new IllegalStateException("Life artwork has no visible pixels");
        return (top + bottom) / 2.0;
    }
}
