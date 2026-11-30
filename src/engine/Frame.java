package engine;

import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;

import javax.swing.JFrame;

import screen.Screen;

/**
 * Implements a frame to show screens on.
 * 
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 * 
 */
@SuppressWarnings("serial")
public class Frame extends JFrame {

	/** Frame width. */
	private int width;
	/** Frame height. */
	private int height;
	/** Screen currently shown. */
	private Screen currentScreen;
	/** How many times bigger than the game's own size the window shows it. */
	private double scale = 1;

	/**
	 * Initializes the new frame.
	 * 
	 * @param width
	 *            Frame width.
	 * @param height
	 *            Frame height.
	 */
	public Frame(final int width, final int height) {
		this(width, height, 1);
	}

	/**
	 * Initializes the new frame, shown bigger than the game draws.
	 *
	 * The game keeps drawing at its own size (so nothing about gameplay
	 * changes); the window shows that picture scaled up. The scale is
	 * lowered when the window would not fit on the screen.
	 *
	 * @param width
	 *            Frame width before scaling.
	 * @param height
	 *            Frame height before scaling.
	 * @param scale
	 *            Wanted window scale, 1 or more.
	 */
	public Frame(final int width, final int height, final double scale) {
		setSize(width, height);
		setResizable(false);
		setDefaultCloseOperation(EXIT_ON_CLOSE);

		setLocationRelativeTo(null);
		setVisible(true);

		Insets insets = getInsets();
		this.width = width - insets.left - insets.right;
		this.height = height - insets.top + insets.bottom;
		this.scale = fitScale(scale, insets);
		if (this.scale != 1) {
			setSize((int) Math.round(this.width * this.scale) + insets.left
					+ insets.right, (int) Math.round(this.height * this.scale)
					+ insets.top + insets.bottom);
			setLocationRelativeTo(null);
		}
		Core.getInputManager().setScale(this.scale);
		setTitle("Invaders");

		addKeyListener(Core.getInputManager());

		getContentPane().addMouseMotionListener(Core.getInputManager());
		getContentPane().addMouseListener(Core.getInputManager());

	}
	/**
	 * @return The wanted scale, lowered so the window fits on the screen,
	 *         and never below 1.
	 */
	private double fitScale(final double wanted, final Insets insets) {
		if (wanted <= 1)
			return 1;
		Rectangle room = GraphicsEnvironment.getLocalGraphicsEnvironment()
				.getMaximumWindowBounds();
		double fit = Math.min(
				(double) (room.width - insets.left - insets.right) / this.width,
				(double) (room.height - insets.top - insets.bottom) / this.height);
		return Math.max(1, Math.min(wanted, fit));
	}

	/**
	 * Getter for how much bigger the window shows the game.
	 *
	 * @return Window scale, 1 or more.
	 */
	public final double getScale() {
		return this.scale;
	}

	/**
	 * Sets current screen.
	 * 
	 * @param screen
	 *            Screen to show.
	 * @return Return code of the finished screen.
	 */
	public final int setScreen(final Screen screen) {
		currentScreen = screen;
		currentScreen.initialize();
		return currentScreen.run();
	}

	/**
	 * Getter for frame width.
	 * 
	 * @return Frame width.
	 */
	public final int getWidth() {
		return this.width;
	}

	/**
	 * Getter for frame height.
	 * 
	 * @return Frame height.
	 */

	public final int getHeight() {
		return this.height;
	}
}
