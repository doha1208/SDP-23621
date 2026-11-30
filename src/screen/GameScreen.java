package screen;


import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import engine.CoinDropManager;
import engine.ControlKeys;
import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import engine.ShipConfig;
import engine.CurrencyManager;
import engine.GameSettings;
import engine.GameState;
import engine.Achievement;
import engine.DamageDimEffect;
import engine.LightningChain;
import engine.GameEvents;
import engine.GlitchEffect;
import engine.PurchaseManager;
import engine.MeteorManager;
import engine.ScreenShake;
import engine.PointsEffect;
import engine.PlayerSounds;
import engine.soundEngine.ItemSounds;
import entity.Bullet;
import entity.BulletPool;
import entity.Coin;
import entity.CoinPool;
import entity.Entity;
import entity.boss.BossFight;
import entity.boss.BossHit;
import entity.boss.BossHud;
import entity.boss.BossRoster;
import entity.enemy.Enemy;
import entity.enemy.EnemyBullet;
import entity.enemy.EnemyManager;
import entity.enemy.LevelDirector;
import level.LevelDirectors;
import level.TimedRun;
import entity.Particle;
import entity.Ship;
import entity.ShipDash;
import item.ItemSystem;
import item.ItemAPI.EventType;
import item.ItemAPI.ItemEvent;

/**
 * Implements the game screen, where the action happens.
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 *
 */
public class GameScreen extends Screen {

	/** Milliseconds until the screen accepts user input: a short START banner (Team Entities, was a 6 s countdown). */
	private static final int INPUT_DELAY = 900;
	/** Bonus score for each life remaining at the end of the level. */
	private static final int LIFE_SCORE = 100;
	/** Time from finishing the level to screen change. */
	private static final int SCREEN_CHANGE_INTERVAL = 1500;
	/** Longest wait for leftover item drops to reach the ship after a clear (Team Entities). */
	private static final int MAX_GATHER_MILLIS = 4000;
	// Game over animation timings. AUTHORED BY: VFX TEAM (Effection)
	/** Pause after the player ship explodes, before enemies disappear. */
	private static final int GAME_OVER_PAUSE = 500;
	/** Time between the first enemy rows starting to shrink on game over. */
	private static final int GAME_OVER_ROW_INTERVAL_START = 400;
	/** Fastest time between enemy rows starting to shrink on game over. */
	private static final int GAME_OVER_ROW_INTERVAL_MIN = 250;
	/** Reduction of the row interval after each enemy row starts. */
	private static final int GAME_OVER_ROW_INTERVAL_STEP = 50;
	/** Time an enemy takes to shrink and fade out on game over. */
	private static final int GAME_OVER_SHRINK_DURATION = 450;
	/** Time after the last enemy disappears before the banner appears. */
	private static final int GAME_OVER_LAST_ROW_HOLD = 400;
	/** Text of the game over banner. */
	private static final String GAME_OVER_TEXT = "GAME OVER";
	/** Time between each letter of the game over banner appearing. */
	private static final int GAME_OVER_TYPE_INTERVAL = 100;
	/** Time the game over banner stays on or off while blinking. */
	private static final int GAME_OVER_BLINK_INTERVAL = 200;
	/** Number of times the game over banner blinks. */
	private static final int GAME_OVER_BLINK_COUNT = 3;
	/** Time the game over banner stays steady before fading out. */
	private static final int GAME_OVER_TEXT_HOLD = 600;
	/** Time the fade to black takes before the game over menu. */
	private static final int GAME_OVER_FADE_DURATION = 800;
	/** How long an achievement unlock popup remains visible. */
	private static final int ACHIEVEMENT_POPUP_INTERVAL = 3000;
	/** Time used for the popup to slide in. */
	private static final int ACHIEVEMENT_POPUP_SLIDE_IN = 250;
	/** Time used for the popup to slide out. */
	private static final int ACHIEVEMENT_POPUP_SLIDE_OUT = 350;
	/** Height of the interface separation line. */
	private static final int SEPARATION_LINE_HEIGHT = 40;
	/** Height of the solid band behind the score bar; the item bar starts below it. */
	private static final int HUD_BAND_HEIGHT = 42;
	/**
	 * Screen shake for an enemy kill, as a share of the full shake (5 px).
	 * Rams, boss parts and the warp-in still shake at full power.
	 */
	private static final float KILL_SHAKE_SHARE = 0.4f;
	/** Gap between the ship's starting row and the bottom of the screen. */
	private static final int SHIP_BOTTOM_GAP = 30;
	/** Lives at or below this value start the glitch. */
	private static final int LOW_HEALTH_LIVES = 1;
	/** Low-life effect duration (ms). */
	private static final int LOW_HEALTH_EFFECT_DURATION = 5000;
	/** Coins awarded when a regular enemy's drop chance succeeds. */
	private static final int COIN_VALUE = 1;
	/** Delay before the extra score boost popup follows the normal one (ms, Team CS). */
	private static final int SCORE_BOOST_POPUP_DELAY = 250;
	/** The extra score boost popup starts this much lower, so the two can be told apart (px, Team CS). */
	private static final int SCORE_BOOST_POPUP_OFFSET_Y = 14;
	/** Minimum time between two pause-key toggles, to debounce the key. */
	private static final int PAUSE_KEY_DEBOUNCE = 200;
	/** Minimum time between two pause-menu cursor moves. */
	private static final int PAUSE_SELECTION_DEBOUNCE = 200;

	/**
	 * Options listed in the pause menu, in the order they are drawn.
	 */
	private enum PauseOption {
		/** Closes the pause menu and continues the level. */
		RESUME("Resume"),
		/** Restarts the current level from the beginning. */
		RESTART("Restart"),
		/** Ends the run and returns to the score / main menu flow. */
		QUIT("Quit to menu");

		/** Text drawn for this option. */
		private final String label;

		PauseOption(final String label) {
			this.label = label;
		}

		/**
		 * @return Text drawn for this option.
		 */
		private String getLabel() {
			return this.label;
		}

		/**
		 * @return Option below this one, wrapping around to the top.
		 */
		private PauseOption next() {
			PauseOption[] values = values();
			return values[(this.ordinal() + 1) % values.length];
		}

		/**
		 * @return Option above this one, wrapping around to the bottom.
		 */
		private PauseOption previous() {
			PauseOption[] values = values();
			return values[(this.ordinal() - 1 + values.length) % values.length];
		}
	}

	/** Scrolling background owned by this level, independent of the title. */
	private final Starfield starfield;

	/** Current game difficulty settings. */
	private GameSettings gameSettings;
	/** Current difficulty level number. */
	private int level;
	/** Highest y the top of the ship may reach, from res/ship.properties. */
	private int shipTopY;
	/** Frames the ship blinks and cannot be hit after losing a life, from res/ship.properties. */
	private int shipInvincibleFrames;
	/** Enemies and enemy bullets of this level (Team Entities enemy overhaul). */
	private EnemyManager enemyManager;
	/** Decides when enemies spawn; normal stages only. */
	private LevelDirector levelDirector;
	/** Player's ship. */
	private Ship ship;
	/** Warp In effect, null if not bought. AUTHORED BY: VFX TEAM (Effection) */
	private engine.WarpIn warpIn;
	/** Time from finishing the level to screen change. */
	private Cooldown screenFinishedCooldown;

	// Game over animation state. AUTHORED BY: VFX TEAM (Effection)
	/** Time until the next enemy row explodes on game over. */
	private Cooldown gameOverRowCooldown;
	/** Current time between enemy rows starting to shrink on game over. */
	private int gameOverRowInterval;
	/** Enemies shrinking on game over, with the moment each one started. */
	private Map<Entity, Long> shrinkingEnemies;
	/** Moment the last enemy disappeared, 0 while enemies remain. */
	private long gameOverLastEnemyGone;
	/** Moment the game over banner starts appearing. */
	private long gameOverBannerStart;
	/** Checks if the game over sequence is playing. */
	private boolean gameOverActive;
	/** Checks if the game over banner is shown. */
	private boolean showGameOverText;

	/** Time until the achievement unlock popup closes. */
	private Cooldown achievementPopupCooldown;
	/** Achievement currently shown in the unlock popup. */
	private Achievement unlockedAchievement;
	/** Achievements waiting to be shown in the unlock popup. */
	private Queue<Achievement> achievementPopupQueue;
	/** Time when the current achievement popup started. */
	private long achievementPopupStartedAt;
	/** Set of all bullets fired by on screen ships. */
	private Set<Bullet> bullets;
	/** Set of coins currently dropped and falling on screen. */
	private Set<Coin> coins;
	/** Coins picked up since this level (or its last restart) began. They
	 * are already banked in CurrencyManager, so a restart has to take them
	 * back, or restarting would be a free coin farm. */
	private int coinsCollectedThisLevel;
	/** Decides, with a low configurable chance, whether a kill drops a
	 * coin, so currency income doesn't scale 1:1 with kills. */
	private CoinDropManager coinDropManager;
	/** Current score. */
	private int score;
	/** Player lives left. */
	private int lives;
	/** Total bullets shot by the player. */
	private int bulletsShot;
	/** Total ships destroyed by the player. */
	private int shipsDestroyed;
    /** Total coins collected by the player. */
    private int coinsCollected;
	/** Moment the game starts. */
	private long gameStartTime;
	/** Checks if the level is finished. */
	private boolean levelFinished;
	/** When the level finished, to cap the wait for gathered drops (Team Entities). */
	private long levelFinishedAt;
	/** Sparkles from destroyed ships. AUTHORED BY: VFX TEAM (Effection) */
	private List<Particle> particles = new ArrayList<Particle>();
	/** Colors the sparkles can have. AUTHORED BY: VFX TEAM (Effection) */
	private static final Color[] SPARKLE_COLORS = { Color.WHITE,
			Color.YELLOW, Color.ORANGE, Color.CYAN };
	/** Checks if a bonus life is received. */
	private boolean bonusLife;
	/** Timer for the low-life effect. */
	private Cooldown lowHealthTimer;
	/** Lives in the last frame. */
	private int prevLives;
	/** True while the low-life effect is on. */
	private boolean lowHealthActive;

	/** Whether the player has taken actual damage during this run. */
	private boolean tookDamage;
	/** Dims the screen when the player is hit. */
	private DamageDimEffect damageDim;
	/** Lightning Chain kill effect. AUTHORED BY: VFX TEAM (Effection) */
	private LightningChain lightningChain;
	/** Test switch: java -Dvfx.lightning=true turns it on without buying. */
	private static final boolean LIGHTNING_ON = Boolean.getBoolean("vfx.lightning");
	/** True when Lightning Chain is bought and switched on (or the test switch is on). */
	private boolean lightningOn;
	/** Glitch effect for low health. */
	private GlitchEffect glitch;
	/** Screen shake when an enemy is destroyed. */
	private ScreenShake screenShake;
	/** True if Comet Trail is bought and switched on. AUTHORED BY: VFX TEAM (Effection) */
	private boolean cometTrailOn;
	/** Bonus meteor and its diamonds. AUTHORED BY: VFX TEAM (Effection) */
	private MeteorManager meteors;
	/** Points shown when enemies are destroyed. AUTHORED BY: VFX TEAM (Effection) */
	private PointsEffect pointsEffect;
	/** Ghost Trail ship effect, null if not bought or switched off. AUTHORED BY: VFX TEAM (Effection) */
	private engine.GhostTrail ghostTrail;
	/** Diamonds earned this run but not yet cashed out; lost on death,
	 * banked into DiamondManager only when the player cashes out. */
	private int pendingDiamonds;
	/** Levels cleared alive during the current run. */
	private int levelsCompletedRun;
	/** Score boost popups waiting to be shown (Team CS): {due time, x, y, points, bonus ship 1/0}. */
	private List<long[]> scoreBoostPopups;
	/** Item system of this run (Team CS). Kept across levels by ItemSystem. */
	private ItemSystem items;
	/** Item slot keys (Z, X, C, ...) held last frame, so holding a key uses it once. */
	private boolean[] itemSlotKeysHeld = new boolean[9];
	/** Dash dodge of the ship (Team CS). */
	private ShipDash dash;
	/** Dash charge bar: gap below the ship and height, in pixels. */
	private static final int DASH_BAR_GAP = 3;
	private static final int DASH_BAR_HEIGHT = 2;
	/** Dash charge bar colours: empty part, filled part. */
	private static final Color DASH_BAR_EMPTY = new Color(60, 60, 60);
	private static final Color DASH_BAR_FILL = new Color(170, 190, 200);
	/** Dash key held last frame, so holding it dashes only once. */
	private boolean dashKeyHeld;
	/** Afterimages and thrust while the ship dashes (Team CS). */
	private engine.DashVisualEffect dashEffect;
	/** Gameplay frames fed to the dash look; stops while paused. */
	private long dashEffectFrames;
	/** Skin chosen in Customize; animated skins change colour each frame (GoG). */
	private shop.Skin skin;
	/** Whether gameplay is currently paused. */
	private boolean paused;
	/** Wall-clock time when the current pause began. */
	private long pauseStartedAt;
	/** Debounces the pause key so holding it doesn't toggle every frame. */
	private Cooldown pauseKeyCooldown;
	/** Debounces cursor moves in the pause menu. */
	private Cooldown pauseSelectionCooldown;
	/** Option the cursor is on in the pause menu. */
	private PauseOption pauseSelection;
	/** Score the level started with, restored by "Restart". */
	private final int initialScore;
	/** Lives the level started with (bonus life included), restored by
	 * "Restart". */
	private final int initialLives;
	/** Bullets-shot count the level started with, restored by "Restart". */
	private final int initialBulletsShot;
	/** Ships-destroyed count the level started with, restored by
	 * "Restart". */
	private final int initialShipsDestroyed;
	/** Pending diamonds the level started with, restored by "Restart". */
	private final int initialPendingDiamonds;
	private final int initialLevelsCompletedRun;

	/** Boss of stages 5 and 10 (Team Entities boss overhaul); null on normal stages. */
	private BossFight boss;
	/** Shortest wait between two timed item drops in a boss fight, seconds. */
	private static final double BOSS_ITEM_MIN_SECONDS = 8;
	/** Longest wait between two timed item drops in a boss fight, seconds. */
	private static final double BOSS_ITEM_MAX_SECONDS = 14;
	/** Frames until the next timed item drop in a boss fight. */
	private int bossItemFrames = -1;
	/** Default menu flow; the original constructor remains for stage diagnostics. */
	private final boolean timedRunMode;
	private TimedRun timedRun;

	/**
	 * Constructor, establishes the properties of the screen.
	 *
	 * @param gameState
	 *            Current game state.
	 * @param gameSettings
	 *            Current game settings.
	 * @param bonusLife
	 *            Checks if a bonus life is awarded this level.
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 */
	public GameScreen(final GameState gameState,
					  final GameSettings gameSettings, final boolean bonusLife,
					  final int width, final int height, final int fps) {
		this(gameState, gameSettings, bonusLife, width, height, fps, false);
	}

	/** Creates either the normal timed run or an explicit legacy stage diagnostic. */
	public GameScreen(final GameState gameState,
			final GameSettings gameSettings, final boolean bonusLife,
			final int width, final int height, final int fps, final boolean timed) {
		super(width, height, fps);
		this.timedRunMode = timed;

		this.starfield = new Starfield(width, height);
		this.gameSettings = gameSettings;
		this.bonusLife = bonusLife;
		this.level = gameState.getLevel();
		this.score = gameState.getScore();
		this.lives = gameState.getLivesRemaining();
		if (this.bonusLife)
			this.lives++;
		this.bulletsShot = gameState.getBulletsShot();
		this.shipsDestroyed = gameState.getShipsDestroyed();
		this.pendingDiamonds = gameState.getPendingDiamonds();
		this.levelsCompletedRun = gameState.getLevelsCompletedRun();
        this.coinsCollected = gameState.getCoinsCollected();
		this.tookDamage = false;



		// Snapshot of how the level started, so "Restart" has something to
		// come back to.
		this.initialScore = this.score;
		this.initialLives = this.lives;
		this.initialBulletsShot = this.bulletsShot;
		this.initialShipsDestroyed = this.shipsDestroyed;
		this.initialPendingDiamonds = this.pendingDiamonds;
		this.initialLevelsCompletedRun = this.levelsCompletedRun;
	}

	/**
	 * Initializes basic screen properties, and adds necessary elements.
	 */
	public final void initialize() {
		super.initialize();
		this.timedRun = this.timedRunMode ? new TimedRun() : null;
		this.gameOverActive = false;
		this.showGameOverText = false;
		this.shrinkingEnemies = null;
		this.gameOverLastEnemyGone = 0;
		this.gameOverBannerStart = 0;
		this.particles.clear();
		this.itemSlotKeysHeld = new boolean[9];
		SoundManager.getInstance().playBgm(Sound.BGM_GAME);

		// Initialize the player in both boss and normal stages.
		this.ship = new Ship(this.width / 2, this.height - SHIP_BOTTOM_GAP,
				Core.getSelectedShipType());
		this.ship.setAimTargets(this::aliveEnemyCenters); // spread aimed shot (Team Entities)
		this.dash = new ShipDash(); // Team CS
		this.dashEffect = new engine.DashVisualEffect();
		// Never above the line under the score bar, never below the start row.
		this.shipTopY = Math.max(SEPARATION_LINE_HEIGHT,
				Math.min(this.height - SHIP_BOTTOM_GAP,
						(int) (this.height * ShipConfig.topLimit())));
		this.shipInvincibleFrames = (int) Math.round(
				ShipConfig.invincibleSeconds() * this.fps);

		// Distinct mid-boss and final boss encounters.
		this.enemyManager = new EnemyManager(this.width, this.height,
				SEPARATION_LINE_HEIGHT);
		if (!this.timedRunMode && (this.level == 5 || this.level == 10)) {
			this.boss = BossRoster.create(this.level, this.width, this.height,
					SEPARATION_LINE_HEIGHT);
			this.levelDirector = null;
		} else {
			this.boss = null;
			this.levelDirector = this.timedRunMode ? LevelDirectors.forTimedRun()
					: LevelDirectors.forLevel(this.level);
		}
		// Skin chosen in Customize (GoG - Currency System).
		this.skin = PurchaseManager.getInstance().getSelectedSkin();
		this.ship.setSkinColor(this.skin.getColor());
		// Ship look chosen in Customize (A1): only the sprite changes.
		shop.ShapeSkin shape = PurchaseManager.getInstance()
				.getSelectedShape(this.ship.getType());
		this.ship.setShapeSprite(shape == null ? null : shape.getSprite());
		this.screenFinishedCooldown = Core.getCooldown(SCREEN_CHANGE_INTERVAL);
		this.lowHealthTimer = Core.getCooldown(LOW_HEALTH_EFFECT_DURATION);
		this.prevLives = this.lives;
		this.lowHealthActive = false;
		this.bullets = new HashSet<Bullet>();
		this.cometTrailOn = PurchaseManager.getInstance().isEffectOn("comet_trail"); // AUTHORED BY: VFX TEAM (Effection)
		this.damageDim = new DamageDimEffect(900, 0.75f,
				new java.awt.Color(150, 0, 0));  //new update dim effect
		GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
		this.lightningChain = new LightningChain(); // AUTHORED BY: VFX TEAM (Effection)
		this.lightningOn = LIGHTNING_ON || PurchaseManager.getInstance().isEffectOn("lightning_chain");   // Lightning Chain, on unless switched off in Customize.
		GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		this.glitch = new GlitchEffect();
		this.screenShake = new ScreenShake();
		this.meteors = new MeteorManager(this.level, this.width, this.height,SEPARATION_LINE_HEIGHT);
		this.pointsEffect = new PointsEffect(SEPARATION_LINE_HEIGHT);
		this.scoreBoostPopups = new ArrayList<long[]>(); // Item System (Team CS)
		// Warp In effect, null if not bought or switched off. AUTHORED BY: VFX TEAM (Effection) */
		if (PurchaseManager.getInstance().isEffectOn("warp_in")) {
			this.warpIn = new engine.WarpIn();
			this.warpIn.startLevel(INPUT_DELAY);
		}
		if (PurchaseManager.getInstance().isEffectOn("ghost_trail"))		// Ghost Trail, on unless switched off in Customize. AUTHORED BY: VFX TEAM (Effection)
			this.ghostTrail = new engine.GhostTrail();
		this.coins = new HashSet<Coin>();
		this.coinsCollectedThisLevel = 0;
		this.achievementPopupQueue = new LinkedList<Achievement>();
		this.coinDropManager = new CoinDropManager();
		this.pauseKeyCooldown = Core.getCooldown(PAUSE_KEY_DEBOUNCE);
		this.pauseSelectionCooldown = Core.getCooldown(PAUSE_SELECTION_DEBOUNCE);
		this.pauseSelection = PauseOption.RESUME;
		this.pauseStartedAt = 0;

		// Item System (Team CS): level 1 starts a new run, later levels keep it.
		this.items = ItemSystem.forLevel(this.level);
		this.items.beginLevel(this.level, this.width, this.height, this.ship,
				new ItemSystem.GameHooks() {
					public int getLives() { return lives; }
					public void addLife() { lives++; }
					public void addScore(final int points) { score += points; }
				});

		// Special input delay / countdown.
		this.gameStartTime = System.currentTimeMillis();
		this.inputDelay = Core.getCooldown(INPUT_DELAY);
		this.inputDelay.reset();
	}

	/**
	 * Starts the 5 s low-life effect when lives become 1. Stops on timeout
	 * or life gain.
	 * AUTHORED BY: VFX TEAM (Effection)
	 */
	private void updateLowHealthEffect() {
		boolean lowHealth = this.lives > 0 && this.lives <= LOW_HEALTH_LIVES;
		if (lowHealth && this.lives != this.prevLives)
			this.lowHealthTimer.reset();
		this.prevLives = this.lives;
		this.lowHealthActive = lowHealth && !this.lowHealthTimer.checkFinished();
	}

	/**
	 * Starts the action.
	 *
	 * @return Next screen code.
	 */
	public final int run() {
		try {
			super.run();
		} finally {
			GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
			GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		}

		this.items.endLevel(); // Item System (Team CS)


		if (!didQuit() && this.lives > 0)
			this.score += LIFE_SCORE * (this.lives - 1);
		this.logger.info("Screen cleared with a score of " + this.score);

		return this.returnCode;
	}

	/**
	 * Updates the elements on screen and checks for events.
	 */
	protected final void update() {
		updateState();
		draw();
	}

	/** Gameplay update kept separate from rendering for headless regression checks. */
	private void updateState() {
		super.update();
		// Item System (Team CS): item bonuses on top of the base fire rate,
		// bullet speed and movement speed (stacks and the boost item).
		this.ship.setItemBonuses(
				this.items.fireRateBonus(this.ship.getBaseFireRate()),
				this.items.bulletSpeedBonus(),
				this.items.movementSpeedBonus(this.ship.getBaseSpeed()));
		// Animated skins (GoG); plain skins return the same colour.
		this.ship.setSkinColor(this.skin.colorAt(System.currentTimeMillis()));

		if (!this.levelFinished && inputManager.isKeyDown(KeyEvent.VK_P)
				&& this.pauseKeyCooldown.checkFinished()) {
			if (this.paused)
				resumeGameplay();
			else {
				this.paused = true;
				this.pauseStartedAt = System.currentTimeMillis();
			}
			this.pauseKeyCooldown.reset();
			// Ghost Trail starts fresh after a pause. AUTHORED BY: VFX TEAM (Effection)
			if (this.ghostTrail != null)
				this.ghostTrail.clear();
			this.pauseSelection = PauseOption.RESUME;
			this.logger.info(this.paused ? "Game paused" : "Game resumed");
		}

		if (this.paused) {
			this.items.pauseClock();
			if (this.timedRun != null)
				this.timedRun.update(System.nanoTime(), false, this.lives, false);
			updatePauseMenu();
			return;
		}

		// Keep scrolling during the countdown and transitions, but not pause.
		this.starfield.update();

		if (this.inputDelay.checkFinished() && !this.levelFinished) {

			if (!this.ship.isDestroyed()) {
				boolean moveRight = inputManager.isKeyDown(KeyEvent.VK_RIGHT)
						|| inputManager.isKeyDown(KeyEvent.VK_D);
				boolean moveLeft = inputManager.isKeyDown(KeyEvent.VK_LEFT)
						|| inputManager.isKeyDown(KeyEvent.VK_A);

				boolean isRightBorder = this.ship.getPositionX()
						+ this.ship.getWidth() + this.ship.getSpeed() > this.width - 1;
				boolean isLeftBorder = this.ship.getPositionX()
						- this.ship.getSpeed() < 1;

				boolean dashing = updateDash(moveLeft, moveRight); // Team CS
				if (moveRight && !isRightBorder && !dashing) {
					this.ship.moveRight();
				}
				if (moveLeft && !isLeftBorder && !dashing) {
					this.ship.moveLeft();
				}
				if (!dashing) // the dash stays a straight sideways move (Team CS)
					moveShipVertically();
				if (inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
					// Count bullets, not trigger pulls: Two Way fires two at
					// once, and accuracy is kills per bullet. The spread back
					// shot is left out; it almost never hits (Team Entities).
					if (this.ship.shoot(this.bullets))
						this.bulletsShot += this.ship.getLastForwardShots();
				}
				useItemSlots(); // Item System (Team CS)
			}

			this.ship.update();
			updateDashEffect(); // Team CS
			if (this.boss != null) {
				this.boss.update(this.enemyManager, playerCenterX(),
						playerCenterY(), this.items.enemiesFrozen());
				updateBossItemDrops();
			} else {
				this.levelDirector.update(this.enemyManager, playerCenterX(),
						playerCenterY());
				// Upgrade catch-up (Team Entities); none in the timed run.
				if (!this.timedRunMode)
					this.items.setStageProgress(this.levelDirector.getProgress());
			}
			// Boss stages use it too, for boss bullets and summoned enemies.
			this.enemyManager.updateEnemies(this.items.enemiesFrozen(),
					playerCenterX(), playerCenterY());
			if (this.boss == null)
				this.meteors.trySpawn(this.enemyManager.countAlive(), this.ship); // VFX meteor needs a normal stage.
			updateLowHealthEffect();
			this.ship.setBlinking(this.lowHealthActive);
		}

		// Item System (Team CS): drops fall/expire, pickups, effect timers.
		if (this.inputDelay.checkFinished() && !this.levelFinished && this.lives > 0)
			this.items.update(this.ship, !this.ship.isDestroyed());
		else if (this.levelFinished && this.lives > 0 && !this.gameOverActive && !didQuit())
			this.items.gatherDrops(this.ship); // Team Entities: leftover drops fly to the ship on a clear.
		else
			this.items.pauseClock();
		manageCollisions();
		showScoreBoostPopups(); // Item System (Team CS)
		cleanBullets();
		this.enemyManager.updateEffects();
		updateParticles(); // AUTHORED BY: VFX TEAM (Effection)
		this.lightningChain.update();
		updateCoins();
		this.pendingDiamonds += this.meteors.update(this.ship,
				!this.levelFinished && this.lives > 0 && this.inputDelay.checkFinished());
		handleItemEvents();
		updateAchievementPopup();
		if (this.timedRun != null && !this.levelFinished)
			updateRunProgress(System.nanoTime());

		// Game over sequence, only when the player runs out of lives. AUTHORED BY: VFX TEAM (Effection)
		if (this.lives == 0 && !this.levelFinished)
			startGameOverSequence();
		if (this.gameOverActive) {
			updateGameOverSequence();
			return;
		}

		boolean isCleared = this.timedRun != null
				? this.timedRun.getPhase() == TimedRun.Phase.WON
				: this.boss != null ? this.boss.isFinished()
				: this.levelDirector.isFinished() && this.enemyManager.isEmpty();
		if ((isCleared || this.lives == 0)
				&& !this.levelFinished) {
			this.levelFinished = true;
			this.levelFinishedAt = System.currentTimeMillis();
			this.screenFinishedCooldown.reset();
			this.enemyManager.clearBullets();
			BulletPool.recycle(this.bullets);
			this.bullets.clear();
			if (this.boss != null)
				this.boss.stop();

			// Level cleared alive: level N is worth N diamonds, kept pending
			// until cashed out (see engine.DiamondManager), and coins still
			// falling are collected so the last kills' drops aren't lost.
			if (isCleared && this.lives > 0) {
				this.levelsCompletedRun++; // Sharpshooter tiers (Mantis)
				SoundManager.getInstance().stopBgm();
				SoundManager.getInstance().playSfx(Sound.VICTORY);
				this.pendingDiamonds += this.level;
				collectRemainingCoins();
				this.pendingDiamonds += this.meteors.collectRemaining(); // VFX TEAM (Effection): collects remaining diamonds from the meteor and adds them to pending
				// A timed clear counts as a campaign win for the existing achievements.
				int achievementLevel = this.timedRunMode ? Core.getNumLevels() : this.level;
				String shipId = Core.getShipId(this.ship.getType());
				showUnlockedAchievements(Core.getAchievementManager()
						.recordFlawlessLevelCompleted(this.tookDamage));
				showUnlockedAchievement(Core.getAchievementManager()
						.recordLevelCompleted(achievementLevel));
                showUnlockedAchievement(Core.getAchievementManager().recordRunCoins(this.coinsCollected));

				showUnlockedAchievement(Core.getAchievementManager()
						.recordLevelCompleted(achievementLevel, shipId, true));

				if (achievementLevel == Core.getNumLevels())
					showUnlockedAchievement(Core.getAchievementManager()
							.recordGameWon(shipId));
			}
		}

		if (this.levelFinished && this.screenFinishedCooldown.checkFinished()
				&& (!this.items.hasDrops()
						|| System.currentTimeMillis() - this.levelFinishedAt > MAX_GATHER_MILLIS)
				&& this.unlockedAchievement == null
				&& this.achievementPopupQueue.isEmpty())
			this.isRunning = false;

	}

	/** Resolve the timer after collisions, so a fatal hit wins a boundary tie. */
	private void updateRunProgress(final long now) {
		TimedRun.Phase before = this.timedRun.getPhase();
		this.timedRun.update(now, this.inputDelay.checkFinished(), this.lives,
				this.boss != null && this.boss.isFinished());
		if (before == TimedRun.Phase.COMBAT
				&& this.timedRun.getPhase() == TimedRun.Phase.BOSS) {
			// Remove ordinary enemies/hazards without treating them as kills.
			this.enemyManager = new EnemyManager(this.width, this.height,
					SEPARATION_LINE_HEIGHT);
			BulletPool.recycle(this.bullets);
			this.bullets.clear();
			this.pendingDiamonds += this.meteors.collectRemaining();
			this.meteors.clear();
			this.boss = BossRoster.create(5, this.width, this.height,
					SEPARATION_LINE_HEIGHT);
			this.logger.info("120 active seconds complete; starting boss: "
					+ this.boss.getName());
		}
	}

	/** True only for the pause menu's abandon action, not a death or clear. */
	public boolean didQuit() {
		return this.timedRun != null && this.timedRun.getPhase() == TimedRun.Phase.QUIT;
	}

	/**
	 * Starts the game over sequence: the player ship explodes, then after a
	 * pause the remaining enemies shrink away row by row.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void startGameOverSequence() {
		SoundManager.getInstance().stopBgm();
		SoundManager.getInstance().playSfx(Sound.GAME_OVER);
		this.levelFinished = true;
		this.gameOverActive = true;

		// Shows the player ship explosion; it stays since the ship is no
		// longer updated.
		this.ship.update();

		BulletPool.recycle(this.bullets);
		this.bullets.clear();
		this.meteors.clear(); // VFX TEAM (Effection):

		// Clears explosions left from enemies shot just before.
		this.enemyManager.removeDestroyed();
		this.enemyManager.clearBullets();
		this.shrinkingEnemies = new LinkedHashMap<Entity, Long>();
		if (this.boss != null)
			this.boss.stop();

		this.gameOverRowInterval = GAME_OVER_ROW_INTERVAL_START;
		this.gameOverRowCooldown = Core.getCooldown(GAME_OVER_PAUSE);
		this.gameOverRowCooldown.reset();
		this.logger.info("Game over, starting disappear sequence.");
	}

	/**
	 * Makes the next enemy row start shrinking, speeding up after each row,
	 * shows the game over banner once no enemies are left, then ends the
	 * screen.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void updateGameOverSequence() {
		long now = System.currentTimeMillis();
		if (this.showGameOverText) {
			if (now - this.gameOverBannerStart
					>= getGameOverFadeStart() + GAME_OVER_FADE_DURATION)
				this.isRunning = false;
			return;
		}

		// Removes enemies that finished shrinking.
		Iterator<Long> starts = this.shrinkingEnemies.values().iterator();
		while (starts.hasNext())
			if (now - starts.next() >= GAME_OVER_SHRINK_DURATION)
				starts.remove();

		if (!this.gameOverRowCooldown.checkFinished())
			return;

		List<Enemy> row = this.enemyManager.removeLowestGroup();
		if (!row.isEmpty()) {
			for (Enemy enemy : row)
				this.shrinkingEnemies.put(enemy, now);
			this.gameOverRowCooldown = Core.getCooldown(
					this.gameOverRowInterval);
			this.gameOverRowCooldown.reset();
			this.gameOverRowInterval = Math.max(GAME_OVER_ROW_INTERVAL_MIN,
					this.gameOverRowInterval - GAME_OVER_ROW_INTERVAL_STEP);
		} else if (this.shrinkingEnemies.isEmpty()) {
			// Short beat on the empty screen before the banner.
			if (this.gameOverLastEnemyGone == 0)
				this.gameOverLastEnemyGone = now;
			if (now - this.gameOverLastEnemyGone >= GAME_OVER_LAST_ROW_HOLD) {
				this.showGameOverText = true;
				this.gameOverBannerStart = now;
			}
		}
	}

	/**
	 * Draws the enemies shrinking and fading away on game over.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void drawShrinkingEnemies() {
		long now = System.currentTimeMillis();
		for (Map.Entry<Entity, Long> entry
				: this.shrinkingEnemies.entrySet()) {
			double progress = (double) (now - entry.getValue())
					/ GAME_OVER_SHRINK_DURATION;
			drawManager.drawEntityShrunk(entry.getKey(), 1 - progress);
		}
	}

	/**
	 * Gets the time, from the banner start, when the fade to black begins.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 *
	 * @return Milliseconds after the banner starts.
	 */
	private int getGameOverFadeStart() {
		return GAME_OVER_TEXT.length() * GAME_OVER_TYPE_INTERVAL
				+ GAME_OVER_BLINK_COUNT * GAME_OVER_BLINK_INTERVAL * 2
				+ GAME_OVER_TEXT_HOLD;
	}

	/**
	 * Draws the game over banner: typed out letter by letter, then blinking,
	 * then the screen fades to black.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void drawGameOverSequence() {
		long elapsed = System.currentTimeMillis() - this.gameOverBannerStart;
		int typeTime = GAME_OVER_TEXT.length() * GAME_OVER_TYPE_INTERVAL;
		int blinkTime = GAME_OVER_BLINK_COUNT * GAME_OVER_BLINK_INTERVAL * 2;

		if (elapsed < typeTime) {
			drawManager.drawGameOverBanner(this, GAME_OVER_TEXT,
					(int) (elapsed / GAME_OVER_TYPE_INTERVAL) + 1);
		} else {
			long blinkElapsed = elapsed - typeTime;
			boolean visible = blinkElapsed >= blinkTime
					|| (blinkElapsed / GAME_OVER_BLINK_INTERVAL) % 2 == 1;
			if (visible)
				drawManager.drawGameOverBanner(this, GAME_OVER_TEXT,
						GAME_OVER_TEXT.length());
		}

		long fadeElapsed = elapsed - getGameOverFadeStart();
		if (fadeElapsed > 0)
			drawManager.drawFadeOverlay(this, (int) (fadeElapsed * 255
					/ GAME_OVER_FADE_DURATION));
	}

	/**
	 * Moves the ship up with W or the up arrow and down with S or the down
	 * arrow. It stays between the top limit set in res/ship.properties and
	 * the row it starts on, which is also where item drops land.
	 */
	private void moveShipVertically() {
		if (inputManager.isKeyDown(KeyEvent.VK_UP)
				|| inputManager.isKeyDown(KeyEvent.VK_W))
			this.ship.moveUp(this.shipTopY);
		if (inputManager.isKeyDown(KeyEvent.VK_DOWN)
				|| inputManager.isKeyDown(KeyEvent.VK_S))
			this.ship.moveDown(this.height - SHIP_BOTTOM_GAP);
	}

	/**
	 * Handles cursor movement and selection while the pause menu is open.
	 */
	private void updatePauseMenu() {
		if (!this.pauseSelectionCooldown.checkFinished())
			return;

		if (inputManager.isKeyDown(KeyEvent.VK_UP)
				|| inputManager.isKeyDown(KeyEvent.VK_W)) {
			this.pauseSelection = this.pauseSelection.previous();
			this.pauseSelectionCooldown.reset();
		} else if (inputManager.isKeyDown(KeyEvent.VK_DOWN)
				|| inputManager.isKeyDown(KeyEvent.VK_S)) {
			this.pauseSelection = this.pauseSelection.next();
			this.pauseSelectionCooldown.reset();
		} else if (inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
			this.pauseSelectionCooldown.reset();
			confirmPauseSelection();
		}
	}

	/**
	 * Carries out whichever pause menu option the cursor was on.
	 */
	private void confirmPauseSelection() {
		switch (this.pauseSelection) {
			case RESUME:
				resumeGameplay();
				break;
			case RESTART:
				restartLevel();
				break;
			case QUIT:
				if (this.timedRun != null) {
					this.timedRun.quit();
					this.pendingDiamonds = 0;
					this.levelFinished = true;
					this.isRunning = false;
					this.paused = false;
					SoundManager.getInstance().stopBgm();
					break;
				}
				// No dedicated "abandon" path exists in the screen flow,
				// but ending the run the same way running out of lives
				// does takes us straight to the existing score screen,
				// which already offers "back to menu" / "play again".
				this.lives = 0;
				this.paused = false;
				break;
			default:
				break;
		}
	}

	/** Resumes the level without consuming the boss's warning time. */
	private void resumeGameplay() {
		long duration = System.currentTimeMillis() - this.pauseStartedAt;
		this.inputDelay.delayBy(duration);
		this.gameStartTime += duration;
		this.items.pauseClock();
		if (this.timedRun != null)
			this.timedRun.update(System.nanoTime(), false, this.lives, false);
		this.paused = false;
		this.pauseStartedAt = 0;
	}

	/**
	 * Restarts the current level: score, lives, bullets shot, ships
	 * destroyed and pending diamonds go back to what they were when the
	 * level began, and every on-screen element is rebuilt from scratch.
	 */
	private void restartLevel() {
		// Upgrades caught in the abandoned try are taken back (Team Entities).
		this.items.endLevelForRestart();
		GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
		GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		BulletPool.recycle(this.bullets);
		if (this.timedRunMode)
			BossRoster.newRun();
		this.score = this.initialScore;
		this.lives = this.initialLives;
		this.bulletsShot = this.initialBulletsShot;
		this.shipsDestroyed = this.initialShipsDestroyed;
		this.pendingDiamonds = this.initialPendingDiamonds;
		this.levelsCompletedRun = this.initialLevelsCompletedRun;
		refundCoinsCollectedThisLevel();
		this.tookDamage = false; // a restarted level can still be flawless
		this.levelFinished = false;
		initialize();
		this.paused = false;
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		drawManager.initDrawing(this);
		drawManager.drawStarfield(this, this.starfield);
		// Achievement popup right above the stars, so the ship, enemies and
		// bullets draw over it instead of being hidden (Team Entities).
		if (this.unlockedAchievement != null)
			drawManager.drawAchievementUnlocked(this, this.unlockedAchievement,
					System.currentTimeMillis() - this.achievementPopupStartedAt,
					ACHIEVEMENT_POPUP_INTERVAL, ACHIEVEMENT_POPUP_SLIDE_IN,
					ACHIEVEMENT_POPUP_SLIDE_OUT);

		if (!this.paused) {
			// Screen shake: move game world only. AUTHORED BY: VFX TEAM (Effection)
			this.screenShake.update();
			drawManager.setWorldOffset(this.screenShake.getOffsetX(),
					this.screenShake.getOffsetY());

			// Ship, enemies, bullets and falling coins are hidden while
			// paused, so the pause menu isn't cluttered by the frozen
			// battlefield behind it - only the top HUD stays visible.
			// Warp In draws the ship itself while it beams in. AUTHORED BY: VFX TEAM (Effection)
			boolean warping = this.warpIn != null
					&& this.warpIn.update(this.ship, this.lives > 0);
			// Ghost Trail behind the ship, gone once the level ends (game over or level clear).
			// AUTHORED BY: VFX TEAM (Effection)
			if (this.ghostTrail != null && (this.levelFinished || warping))
				this.ghostTrail.clear();
			else if (this.ghostTrail != null)
				this.ghostTrail.draw(drawManager, this.ship,
						this.skin.colorAt(System.currentTimeMillis()),
						engine.GhostTrail.isBoosting(this.items));
			if (!warping)
				drawDashTrail(); // Team CS
			// The ship blinks while it cannot be hit after losing a life.
			if (!warping && !this.ship.isBlinkHidden())
				drawManager.drawEntity(this.ship, this.ship.getPositionX(),
						this.ship.getPositionY());
			if (!warping)
				drawDashCharge(); // Team CS
			drawManager.drawWarpIn(this.warpIn, this.ship,
					this.skin.colorAt(System.currentTimeMillis()),
					SEPARATION_LINE_HEIGHT);
			if (this.warpIn != null && this.warpIn.takeImpact())
				this.screenShake.trigger();
			drawManager.drawItemShield(this.ship, this.items); // Item System (Team CS)

			if (this.boss != null)
				this.boss.draw(drawManager);
			this.enemyManager.draw(drawManager);

			// Hit sparkles move with the game world.
			drawManager.drawParticles(this, this.particles,
					SEPARATION_LINE_HEIGHT);
			drawManager.drawLightningChain(this.lightningChain);

			drawManager.drawItemDrops(this.items); // Item System (Team CS)
			for (Bullet bullet : this.bullets) {
				// Comet trail, player bullets only. AUTHORED BY: VFX TEAM (Effection)
				// isPlayerShot: spread back and aimed shots too (Team Entities).
				if (this.cometTrailOn && bullet.isPlayerShot())
					drawManager.drawBulletTrail(bullet);
				drawManager.drawEntity(bullet, bullet.getPositionX(),
						bullet.getPositionY());
			}
			// Stop shake offset before full-screen dim.
			drawManager.setWorldOffset(0, 0);
			// Damage dim (under HUD, so score/lives stay bright). AUTHORED BY: VFX TEAM (Effection)
			drawManager.drawDamageDim(this, this.damageDim);

			// Coins are part of the game world, so they shake too.
			drawManager.setWorldOffset(this.screenShake.getOffsetX(),
					this.screenShake.getOffsetY());
			for (Coin coin : this.coins)
				drawManager.drawCoin(coin, coin.getPositionX(),
						coin.getPositionY());
			this.meteors.draw(drawManager); // VFX TEAM (Effection): draws the meteor and its diamonds
			// HUD must stay still: remove shake offset.
			drawManager.setWorldOffset(0, 0);
		}

		// Points popups (above the dim, under the HUD). AUTHORED BY: VFX TEAM (Effection)
		drawManager.drawPointsEffect(this, this.pointsEffect);

		// Interface. A solid band behind the score bar, down to where the
		// item bar starts (y=42), so enemies entering from the top and the
		// stars do not show through it (Team Entities).
		drawManager.fillBox(0, 0, this.width, HUD_BAND_HEIGHT, Color.BLACK);
		drawManager.drawScore(this, this.score);
		drawManager.drawLives(this, this.lives);
		if (this.timedRun != null)
			drawManager.drawRunProgress(this, this.timedRun.label());
		else
			drawManager.drawLevel(this, this.level);
		// Explicit Y (36, not the 25 default): the level indicator now
		// sits centred at y=14, and the coin icon is tall enough that at
		// y=25 it climbs into the level text above it. Dropping it to its
		// own row below clears both.
		drawManager.drawCoinBalance(this, CurrencyManager.getInstance()
				.getCoins(), 36);
		drawManager.drawDiamonds(this, engine.DiamondManager.getInstance()
				.getDiamonds());
		drawManager.drawHorizontalLine(this, SEPARATION_LINE_HEIGHT - 1);
		drawManager.drawItemHud(this, this.items); // Item System (Team CS)
		// Boss health bar: fixed overlay a row below the item HUD slots
		// (y 43-59, Team CS), so the two never collide.
		BossHud.drawHealthBar(drawManager, this, this.boss, 64);
		// Low-health glitch (covers game + HUD). AUTHORED BY: VFX TEAM (Effection)
		this.glitch.setEnabled(this.lowHealthActive && !this.levelFinished);
		drawManager.drawGlitch(this, this.glitch);

		if (this.paused) {
			String[] options = { PauseOption.RESUME.getLabel(),
					PauseOption.RESTART.getLabel(),
					PauseOption.QUIT.getLabel() };
			drawManager.drawPauseMenu(this, options,
					this.pauseSelection.ordinal());
			drawManager.drawKeyHints(this,
					"w+s / arrows to move, space to select, P to resume");
		}

		// Short START banner before play (skipped while paused, so the pause
		// menu stays visible instead of being painted over). Team Entities:
		// replaces the old level name + 3-2-1 countdown.
		if (!this.paused && !this.inputDelay.checkFinished()) {
			drawManager.drawStartBanner(this, this.level, this.bonusLife);
			drawManager.drawHorizontalLine(this, this.height / 2 - this.height
					/ 12);
			drawManager.drawHorizontalLine(this, this.height / 2 + this.height
					/ 12);
			drawManager.drawItemHint(this, this.items); // Item System (Team CS)
			drawManager.drawKeyHints(this, "P to pause, "
					+ ControlKeys.DASH_LABEL + " to dash");
		}


		// Game over animation. AUTHORED BY: VFX TEAM (Effection)
		if (this.shrinkingEnemies != null)
			drawShrinkingEnemies();
		if (this.showGameOverText)
			drawGameOverSequence();

		drawManager.completeDrawing(this);
	}

	/**
	 * Scatters sparkles from the center of a destroyed ship.
	 * Must be called BEFORE the ship is destroyed, while its position and
	 * size are still valid.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param ship
	 *            Ship that was destroyed.
	 */
	private void spawnSparkles(final Entity ship) {
		float centerX = ship.getPositionX() + ship.getWidth() / 2f;
		float centerY = ship.getPositionY() + ship.getHeight() / 2f;
		for (int i = 0; i < 14; i++) {
			Color color = SPARKLE_COLORS[(int) (Math.random()
					* SPARKLE_COLORS.length)];
			this.particles.add(new Particle(centerX, centerY, color));
		}
	}

	/**
	 * Moves the sparkles and removes the ones that faded away or left the
	 * play area. Called every frame, outside the levelFinished gate, so
	 * sparkles keep fading after a level ends instead of piling up.
	 * Removal happens after the update loop, never during iteration.
	 * AUTHORED BY: VFX TEAM (Effection)
	 */
	private void updateParticles() {
		for (Particle particle : this.particles)
			particle.update();
		this.particles.removeIf(particle -> particle.isDead()
				|| !particle.isInside(0, SEPARATION_LINE_HEIGHT,
				this.width, this.height));
	}

	/**
	 * Cleans bullets that go off screen.
	 */
	private void cleanBullets() {
		Set<Bullet> recyclable = new HashSet<Bullet>();
		for (Bullet bullet : this.bullets) {
			bullet.update();
			if (bullet.getPositionY() < SEPARATION_LINE_HEIGHT
					|| bullet.getPositionY() > this.height
					|| bullet.getPositionX() + bullet.getWidth() < 0
					|| bullet.getPositionX() > this.width)
				recyclable.add(bullet);
		}
		this.bullets.removeAll(recyclable);
		BulletPool.recycle(recyclable);
	}

	/**
	 * Manages collisions between bullets and ships.
	 */
	private void manageCollisions() {
		if (this.levelFinished || this.lives <= 0 || !this.inputDelay.checkFinished())
			return;
		Set<Bullet> recyclable = new HashSet<Bullet>();
		for (Bullet bullet : this.bullets) {
			if (!bullet.isPlayerShot()) { // spread back shot flies down (Team Entities)
				// A dashing or blinking ship dodges: the bullet flies on (Team CS).
				if (checkCollision(bullet, this.ship) && !this.levelFinished
						&& !this.dash.isDashing() && !this.ship.isInvincible()) {
					recyclable.add(bullet);
					hitPlayer();
				}
			} else {
				if (this.boss != null && manageBossHit(bullet)) {
					recyclable.add(bullet);
				} else {
					// A normal bullet stops at the first enemy it hits; only a
					// piercing one (big-bullet ship) goes on through overlapping
					// enemies, hitting each once. Set per ship, not by size.
					boolean piercing = bullet.isPiercing();
					for (Enemy enemy : this.enemyManager) {
						if (enemy.isHittable()
								&& checkCollision(bullet, enemy)
								&& bullet.registerHit(enemy)) { // Pierce item (Team CS)
							recyclable.add(bullet);
							// Surviving hits consume the bullet without awarding kill rewards.
							if (!enemy.takeDamage(1)) {
								SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
								if (piercing)
									continue;
								break;
							}
							this.score += this.items.scoreFor(enemy.getPointValue());
							this.shipsDestroyed++;
							spawnSparkles(enemy);
							enemy.destroy();
							if (this.lightningOn) // Lightning Chain. AUTHORED BY: VFX TEAM (Effection)
								this.lightningChain.onKill(
										enemy.getPositionX() + enemy.getWidth() / 2,
										enemy.getPositionY() + enemy.getHeight() / 2,
										aliveEnemyCenters());
							// Light shake: kills come often now (Team Entities).
							this.screenShake.trigger(KILL_SHAKE_SHARE);
							this.pointsEffect.spawn(
									enemy.getPositionX() + enemy.getWidth() / 2,
									enemy.getPositionY() + enemy.getHeight() / 2,
									enemy.getPointValue());
							queueScoreBoostPopup(enemy, enemy.getPointValue(), false); // Item System (Team CS)
							maybeDropCoin(enemy);
							this.items.onEnemyDefeated(enemy, false);
							showUnlockedAchievement(Core.getAchievementManager()
									.recordEnemyDefeated());
							if (!piercing)
								break;
						}
					}
				}
				// Bonus meteor: only player bullets hit it. VFX TEAM (Effection)
				if (!recyclable.contains(bullet) && this.meteors.tryHit(bullet))
					recyclable.add(bullet);
			}
		}
		recyclable.removeIf(Bullet::piercesThrough); // Pierce item (Team CS)
		this.bullets.removeAll(recyclable);
		BulletPool.recycle(recyclable);
		manageEnemyCollisions();
	}

	/**
	 * Boss fights have no waves to drop items, so one drops in under the
	 * HUD at a random spot every 8 to 14 seconds while the boss is alive.
	 */
	private void updateBossItemDrops() {
		if (this.boss.isDefeated() || this.boss.isFinished()) {
			this.bossItemFrames = -1;
			return;
		}
		if (this.bossItemFrames < 0)
			this.bossItemFrames = nextBossItemFrames();
		if (--this.bossItemFrames > 0)
			return;
		double x = 30 + Math.random() * (this.width - 60);
		this.items.dropAt(x, SEPARATION_LINE_HEIGHT + 40);
		this.bossItemFrames = nextBossItemFrames();
	}

	/** @return Random wait until the next boss-fight item drop, in frames. */
	private int nextBossItemFrames() {
		double seconds = BOSS_ITEM_MIN_SECONDS + Math.random()
				* (BOSS_ITEM_MAX_SECONDS - BOSS_ITEM_MIN_SECONDS);
		return (int) Math.round(seconds * this.fps);
	}

	/**
	 * A player bullet against the boss (Team Entities boss overhaul). Boss
	 * parts give no score and do not count as enemy kills; only the defeat
	 * (and raider drones) score, and only the defeat counts as a kill.
	 *
	 * @param bullet Player bullet.
	 * @return True if the boss took the bullet.
	 */
	private boolean manageBossHit(final Bullet bullet) {
		BossHit hit = this.boss.hit(bullet);
		if (hit == null)
			return false;
		if (!hit.partDestroyed) {
			if (hit.damaged)
				SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
			return true;
		}
		if (hit.points > 0) {
			this.score += this.items.scoreFor(hit.points);
			this.pointsEffect.spawn((int) hit.x, (int) hit.y, hit.points);
		}
		this.screenShake.trigger();
		SoundManager.getInstance().playSfx(Sound.ENEMY_EXPLOSION);
		if (hit.bossDefeated) {
			this.shipsDestroyed++;
			showUnlockedAchievement(Core.getAchievementManager()
					.recordBossDefeated());
			showUnlockedAchievement(Core.getAchievementManager()
					.recordEnemyDefeated());
		}
		return true;
	}

	/**
	 * Enemy bullets, enemy bodies and the boss hitting the player (Team
	 * Entities enemy overhaul). Any enemy that rams the player explodes,
	 * without rewards, however much health it had left. A dashing ship
	 * dodges all of it: bullets fly on and enemies pass by (Team CS).
	 */
	private void manageEnemyCollisions() {
		// A dashing ship, or one still blinking from a hit, lets bullets and
		// enemies pass through (Team CS dash, Team Entities blink).
		if (this.levelFinished || this.dash.isDashing()
				|| this.ship.isInvincible())
			return;
		Iterator<EnemyBullet> enemyBullets = this.enemyManager.getBullets()
				.iterator();
		while (enemyBullets.hasNext())
			if (checkCollision(enemyBullets.next(), this.ship)) {
				enemyBullets.remove();
				hitPlayer();
			}
		if (this.ship.isDestroyed())
			return;
		// Boss lasers, rising attack, body, bombs and drones (Team Entities).
		if (this.boss != null && this.boss.hurts(this.ship)) {
			hitPlayer();
			return;
		}
		for (Enemy enemy : this.enemyManager) {
			if (!enemy.isHittable() || !checkCollision(enemy, this.ship)
					|| !enemy.tryRam())
				continue;
			hitPlayer();
			spawnSparkles(enemy);
			enemy.destroy();
			this.screenShake.trigger();
		}
	}

	/**
	 * The player is hit by a bullet or an enemy: loses a life unless the
	 * ship is still blinking from the last hit or a shield blocks it. The
	 * ship then blinks for a while and cannot be hit, but keeps moving and
	 * shooting; only the last life makes it explode (Team Entities).
	 */
	private void hitPlayer() {
		if (this.levelFinished || this.lives <= 0)
			return;
		if (!this.ship.isDestroyed() && !this.ship.isInvincible()
				&& !this.items.tryBlockHit()) { // Shield item (Team CS)
			this.lives--;
			if (this.lives > 0)
				this.ship.startInvincibility(this.shipInvincibleFrames);
			else
				this.ship.destroy();
			PlayerSounds.playHit(this.lives); // <-- Ajout du son
			this.tookDamage = true; // Survivor tiers (Mantis)
			GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives); // AUTHORED BY: VFX TEAM (Effection)
			this.logger.info("Hit on player ship, " + this.lives
					+ " lives remaining.");
		}
	}

	/** @return Player ship center x. */
	private double playerCenterX() {
		return this.ship.getPositionX() + this.ship.getWidth() / 2.0;
	}

	/** @return Player ship center y. */
	private double playerCenterY() {
		return this.ship.getPositionY() + this.ship.getHeight() / 2.0;
	}

	/**
	 * @return Centers of all enemies that are still alive.
	 *         AUTHORED BY: VFX TEAM (Effection)
	 */
	private java.util.List<java.awt.Point> aliveEnemyCenters() {
		java.util.List<java.awt.Point> centers = new java.util.ArrayList<java.awt.Point>();
		for (Enemy e : this.enemyManager)
			if (e.isHittable())
				centers.add(new java.awt.Point(e.getPositionX() + e.getWidth() / 2,
						e.getPositionY() + e.getHeight() / 2));
		return centers;
	}

	/**
	 * Rolls the coin-drop chance for a just-destroyed regular enemy and, if
	 * it succeeds, drops a coin at its position. A coin does not drop on
	 * every kill on purpose: see {@link CoinDropManager} for why.
	 *
	 * @param destroyedEnemy
	 *            Enemy ship that was just destroyed.
	 */
	private void maybeDropCoin(final Entity destroyedEnemy) {
		if (this.coinDropManager.rollForDrop())
			dropCoin(destroyedEnemy, COIN_VALUE);
	}

	/**
	 * Drops a coin worth the given value from the center of a destroyed
	 * enemy. Used directly for the special ship, which always pays out.
	 *
	 * @param destroyedEnemy
	 *            Enemy ship that was just destroyed.
	 * @param value
	 *            Coins awarded when the coin is collected.
	 */
	private void dropCoin(final Entity destroyedEnemy, final int value) {
		this.coins.add(CoinPool.getCoin(
				destroyedEnemy.getPositionX() + destroyedEnemy.getWidth() / 2,
				destroyedEnemy.getPositionY() + destroyedEnemy.getHeight() / 2,
				value));
	}

	/**
	 * Moves falling coins, hands coins touched by the ship to the
	 * CurrencyManager, updates coins collected in the current run, and recycles coins that leave the screen.
	 */
	private void updateCoins() {
		Set<Coin> recyclable = new HashSet<Coin>();
		for (Coin coin : this.coins) {
			coin.update();
			if (this.lives > 0 && !this.ship.isDestroyed()
					&& checkCollision(coin, this.ship)) {
				CurrencyManager.getInstance().addCoins(coin.getValue());
				this.coinsCollectedThisLevel += coin.getValue();
				this.coinsCollected += coin.getValue();
				recyclable.add(coin);
				this.logger.info("Coin collected, balance: "
						+ CurrencyManager.getInstance().getCoins());
			} else if (coin.getPositionY() > this.height) {
				recyclable.add(coin);
			}
		}
		this.coins.removeAll(recyclable);
		CoinPool.recycle(recyclable);
	}

	/**
	 * Undoes this attempt's coin income when the level is restarted, the
	 * same way score and pending diamonds go back to their starting values,
	 * and returns coins still falling to the pool instead of dropping them.
	 * Never takes more than the current balance, so it can't go negative.
	 */
	private void refundCoinsCollectedThisLevel() {
		CurrencyManager wallet = CurrencyManager.getInstance();
		int refund = Math.min(this.coinsCollectedThisLevel, wallet.getCoins());
		if (refund > 0) {
			wallet.trySpend(refund);
			this.logger.info("Level restarted, took back " + refund
					+ " coins, balance: " + wallet.getCoins());
		}
		// The restarted level's coins no longer count toward the run total.
		this.coinsCollected = Math.max(0,
				this.coinsCollected - this.coinsCollectedThisLevel);
		this.coinsCollectedThisLevel = 0;
		CoinPool.recycle(this.coins);
		this.coins.clear();
	}

	/**
	 * Collects every coin still on screen at once, used when the level is
	 * cleared so drops from the last enemies aren't lost.
	 */
	private void collectRemainingCoins() {
		if (this.coins.isEmpty())
			return;
		int total = 0;
		for (Coin coin : this.coins)
			total += coin.getValue();
		CurrencyManager.getInstance().addCoins(total);
		this.coinsCollectedThisLevel += total;
		this.coinsCollected += total;
		this.logger.info("Level cleared, collected " + total
				+ " remaining coins, balance: "
				+ CurrencyManager.getInstance().getCoins());
		CoinPool.recycle(this.coins);
		this.coins.clear();
	}

	/**
	 * Dash dodge (Team CS): Ctrl dashes the way the ship last moved. While
	 * the dash lasts it moves the ship instead of the arrow keys, and stops
	 * at the screen sides.
	 *
	 * @param moveLeft
	 *            True if a left key is held.
	 * @param moveRight
	 *            True if a right key is held.
	 * @return True if the dash moved the ship this frame.
	 */
	private boolean updateDash(final boolean moveLeft,
			final boolean moveRight) {
		this.dash.face((moveRight ? 1 : 0) - (moveLeft ? 1 : 0));
		boolean dashKey = inputManager.isKeyDown(ControlKeys.DASH);
		if (dashKey && !this.dashKeyHeld)
			this.dash.start();
		this.dashKeyHeld = dashKey;
		if (!this.dash.isDashing()) {
			this.dash.update(); // recharge
			return false;
		}
		int x = this.ship.getPositionX() + this.dash.update();
		int maxX = this.width - 1 - this.ship.getWidth();
		this.ship.setPositionX(Math.max(1, Math.min(x, maxX)));
		return this.dash.isDashing();
	}

	/**
	 * Feeds the dash look one frame of the ship (Team CS). It counts
	 * gameplay frames, so the afterimages freeze while paused, and it
	 * starts fresh after the ship is destroyed.
	 */
	private void updateDashEffect() {
		if (this.ship.isDestroyed()) {
			this.dashEffect.reset();
			return;
		}
		this.dashEffectFrames++;
		this.dashEffect.update(this.dashEffectFrames * 1000.0 / this.fps,
				this.ship.getPositionX(), this.ship.getPositionY(),
				this.dash.isDashing(), this.dash.getDirection(),
				this.ship.getColor());
	}

	/**
	 * Draws the dash afterimages and thrust behind the ship (Team CS).
	 * Hidden once the level is over: the dash stops updating then, and a
	 * frozen trail would stay on screen.
	 */
	private void drawDashTrail() {
		if (!this.levelFinished && !this.ship.isDestroyed())
			drawManager.drawDash(this.dashEffect, this.ship);
	}

	/**
	 * Draws a thin bar under the ship while the dash recharges (Team CS).
	 * It fills up and disappears once the next dash is ready.
	 */
	private void drawDashCharge() {
		double charge = this.dash.getCharge();
		if (charge >= 1 || this.dash.isDashing() || this.ship.isDestroyed()
				|| this.levelFinished)
			return;
		int x = this.ship.getPositionX();
		int y = this.ship.getPositionY() + this.ship.getHeight() + DASH_BAR_GAP;
		int width = this.ship.getWidth();
		drawManager.fillBox(x, y, width, DASH_BAR_HEIGHT, DASH_BAR_EMPTY);
		drawManager.fillBox(x, y, (int) Math.round(width * charge),
				DASH_BAR_HEIGHT, DASH_BAR_FILL);
	}

	/**
	 * Uses an item slot when its key is pressed (Team CS). Z is the first
	 * slot, then X and C (see engine.ControlKeys); holding a key uses the
	 * slot only once.
	 */
	private void useItemSlots() {
		int slots = Math.min(Math.min(this.itemSlotKeysHeld.length,
				ControlKeys.itemSlotCount()),
				this.items.api().getView().slots.size());
		for (int slot = 0; slot < slots; slot++) {
			boolean down = inputManager.isKeyDown(ControlKeys.itemSlotKey(slot));
			if (down && !this.itemSlotKeysHeld[slot])
				this.items.useSlot(slot);
			this.itemSlotKeysHeld[slot] = down;
		}
	}

	/**
	 * While a score boost is on, the normal points popup shows the base
	 * points and a second popup with the extra points follows a moment
	 * later, a little lower (Team CS). The score itself already includes
	 * the extra points.
	 *
	 * @param enemy
	 *            Enemy that was just destroyed.
	 * @param points
	 *            Base points the enemy was worth.
	 * @param bonusShip
	 *            Whether it is the bonus ship (uses its own popup style).
	 */
	private void queueScoreBoostPopup(final Entity enemy, final int points,
									  final boolean bonusShip) {
		int extra = this.items.scoreBonus(points);
		if (extra <= 0)
			return;
		this.scoreBoostPopups.add(new long[] {
				System.currentTimeMillis() + SCORE_BOOST_POPUP_DELAY,
				enemy.getPositionX() + enemy.getWidth() / 2,
				enemy.getPositionY() + enemy.getHeight() / 2
						+ SCORE_BOOST_POPUP_OFFSET_Y, extra,
				bonusShip ? 1 : 0 });
	}

	/** Shows the queued score boost popups whose time has come (Team CS). */
	private void showScoreBoostPopups() {
		long now = System.currentTimeMillis();
		Iterator<long[]> iterator = this.scoreBoostPopups.iterator();
		while (iterator.hasNext()) {
			long[] popup = iterator.next();
			if (popup[0] > now)
				continue;
			if (popup[4] == 1)
				this.pointsEffect.spawnBonus((int) popup[1], (int) popup[2],
						(int) popup[3]);
			else
				this.pointsEffect.spawn((int) popup[1], (int) popup[2],
						(int) popup[3]);
			iterator.remove();
		}
	}

	/**
	 * Takes this frame's item events (Team CS) so they don't pile up. The
	 * item system logs them itself; sound and effects can hook in here.
	 */
	private void handleItemEvents() {
		for (ItemEvent event : this.items.drainEvents()) {
			if (event.type == EventType.ITEM_COLLECTED
					|| event.type == EventType.ITEM_USED)
				ItemSounds.play(event.itemId);
		}
	}

	/**
	 * Displays a popup when an enemy defeat unlocks an achievement.
	 *
	 * @param achievement Newly unlocked achievement, if any.
	 */
	private void showUnlockedAchievement(final Achievement achievement) {
		if (achievement != null)
			this.achievementPopupQueue.add(achievement);
	}

	/** Queues every achievement unlocked by one completed level. */
	private void showUnlockedAchievements(
			final List<Achievement> unlockedAchievements) {
		this.achievementPopupQueue.addAll(unlockedAchievements);
	}

	/** Advances the unlock-popup queue without interrupting gameplay. */
	private void updateAchievementPopup() {
		if (this.unlockedAchievement == null) {
			startNextAchievementPopup();
			return;
		}

		if (System.currentTimeMillis() - this.achievementPopupStartedAt
				>= ACHIEVEMENT_POPUP_INTERVAL) {
			this.unlockedAchievement = null;
			startNextAchievementPopup();
		}
	}

	/** Starts the next queued unlock notification, if there is one. */
	private void startNextAchievementPopup() {
		if (!this.achievementPopupQueue.isEmpty()) {
			this.unlockedAchievement = this.achievementPopupQueue.remove();
			this.achievementPopupStartedAt = System.currentTimeMillis();
		}
	}

	/**
	 * Checks if two entities are colliding.
	 *
	 * @param a
	 *            First entity, the bullet.
	 * @param b
	 *            Second entity, the ship.
	 * @return Result of the collision test.
	 */
	private boolean checkCollision(final Entity a, final Entity b) {
		// Calculate center point of the entities in both axis.
		int centerAX = a.getPositionX() + a.getWidth() / 2;
		int centerAY = a.getPositionY() + a.getHeight() / 2;
		int centerBX = b.getPositionX() + b.getWidth() / 2;
		int centerBY = b.getPositionY() + b.getHeight() / 2;
		// Calculate maximum distance without collision.
		int maxDistanceX = a.getWidth() / 2 + b.getWidth() / 2;
		int maxDistanceY = a.getHeight() / 2 + b.getHeight() / 2;
		// Calculates distance.
		int distanceX = Math.abs(centerAX - centerBX);
		int distanceY = Math.abs(centerAY - centerBY);

		return distanceX < maxDistanceX && distanceY < maxDistanceY;
	}

	/**
	 * Returns a GameState object representing the status of the game.
	 *
	 * @return Current game state.
	 */
	public final GameState getGameState() {
		return new GameState(this.level, this.score, this.lives,
				this.bulletsShot, this.shipsDestroyed, this.pendingDiamonds,
				this.levelsCompletedRun, this.coinsCollected);
	}
}
