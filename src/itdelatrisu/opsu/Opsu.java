/*
 * opsu! - 一个开源的osu!客户端
 * 版权所有 (C) 2014-2017 Jeffrey Han
 *
 * opsu!是自由软件：你可以重新分发它并修改它
 * 根据GNU通用公共许可证的条款，由
 * 自由软件基金会，许可证版本3或
 * (根据你的选择)任何更高版本。
 *
 * opsu!的发布是希望它能被使用，
 * 但没有任何保证；甚至没有暗示的保证
 * 适销性或特定用途的适用性。请参见
 * GNU通用公共许可证了解更多信息。
 *
 * 你应该已经收到了一份GNU通用公共许可证
 * 如果没有，请参阅 <http://www.gnu.org/licenses/>。
 */

package itdelatrisu.opsu;

import itdelatrisu.opsu.audio.MusicController;
import itdelatrisu.opsu.db.DBController;
import itdelatrisu.opsu.downloads.DownloadList;
import itdelatrisu.opsu.downloads.Updater;
import itdelatrisu.opsu.options.Options;
import itdelatrisu.opsu.states.ButtonMenu;
import itdelatrisu.opsu.states.DownloadsMenu;
import itdelatrisu.opsu.states.Game;
import itdelatrisu.opsu.states.GamePauseMenu;
import itdelatrisu.opsu.states.GameRanking;
import itdelatrisu.opsu.states.MainMenu;
import itdelatrisu.opsu.states.SongMenu;
import itdelatrisu.opsu.states.Splash;
import itdelatrisu.opsu.ui.UI;
import itdelatrisu.opsu.video.FFmpeg;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;

import org.newdawn.slick.GameContainer;
import org.newdawn.slick.Input;
import org.newdawn.slick.SlickException;
import org.newdawn.slick.state.StateBasedGame;
import org.newdawn.slick.state.transition.EasedFadeOutTransition;
import org.newdawn.slick.state.transition.FadeInTransition;
import org.newdawn.slick.util.DefaultLogSystem;
import org.newdawn.slick.util.FileSystemLocation;
import org.newdawn.slick.util.Log;
import org.newdawn.slick.util.ResourceLoader;
import org.sqlite.SQLiteErrorCode;
import org.sqlite.SQLiteException;

/**
 * Main class.
 * <p>
 * Creates game container, adds all other states, and initializes song data.
 */
public class Opsu extends StateBasedGame {
	/** 游戏状态枚举定义 */
	public static final int
		STATE_SPLASH        = 0,  // 启动画面状态
		STATE_MAINMENU      = 1,  // 主菜单状态
		STATE_BUTTONMENU    = 2,  // 按钮菜单状态
		STATE_SONGMENU      = 3,  // 歌曲选择菜单状态
		STATE_GAME          = 4,  // 游戏主状态
		STATE_GAMEPAUSEMENU = 5,  // 游戏暂停菜单状态
		STATE_GAMERANKING   = 6,  // 游戏排名状态
		STATE_DOWNLOADSMENU = 7;  // 下载菜单状态

	/**
	 * 构造函数。
	 * @param name 程序名称
	 */
	public Opsu(String name) {
		super(name);
	}

	@Override
	public void initStatesList(GameContainer container) throws SlickException {
		addState(new Splash(STATE_SPLASH));           // 添加启动画面状态
		addState(new MainMenu(STATE_MAINMENU));       // 添加主菜单状态
		addState(new ButtonMenu(STATE_BUTTONMENU));   // 添加按钮菜单状态
		addState(new SongMenu(STATE_SONGMENU));       // 添加歌曲选择菜单状态
		addState(new Game(STATE_GAME));               // 添加游戏状态
		addState(new GamePauseMenu(STATE_GAMEPAUSEMENU)); // 添加游戏暂停菜单状态
		addState(new GameRanking(STATE_GAMERANKING)); // 添加游戏排名状态
		addState(new DownloadsMenu(STATE_DOWNLOADSMENU)); // 添加下载菜单状态
	}

	/**
	 * Launches opsu!.
	 */
	public static void main(String[] args) {
		// log all errors to a file
		Log.setVerbose(false);
		try {
			DefaultLogSystem.out = new PrintStream(new FileOutputStream(Options.LOG_FILE, true));
		} catch (FileNotFoundException e) {
			Log.error(e);
		}

		// set default exception handler
		Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
			@Override
			public void uncaughtException(Thread t, Throwable e) {
				ErrorHandler.error("** Uncaught Exception! **", e, true);
				System.exit(1);
			}
		});

		// parse configuration file
		try {
			Options.parseOptions();
		} catch (UnsatisfiedLinkError e) {
			Log.error(e);
		}

		// initialize databases
		try {
			DBController.init();
		} catch (SQLiteException e) {
			// probably locked by another instance
			if (e.getErrorCode() == SQLiteErrorCode.SQLITE_BUSY.code) {
				Log.error(e);
				errorAndExit(
					null,
					String.format(
						"%s could not be launched for one of these reasons:\n" +
						"- An instance of %s is already running.\n" +
						"- A database is locked for another reason (unlikely). ",
						OpsuConstants.PROJECT_NAME,
						OpsuConstants.PROJECT_NAME
					),
					false
				);
			} else
				errorAndExit(e, "The databases could not be initialized.", true);
		} catch (ClassNotFoundException e) {
			errorAndExit(e, "Could not load sqlite-JDBC driver.", true);
		} catch (Exception e) {
			errorAndExit(e, "The databases could not be initialized.", true);
		}

		// load natives
		File nativeDir;
		if (!Utils.isJarRunning() && (
		    (nativeDir = new File("./target/natives/")).isDirectory() ||
		    (nativeDir = new File("./build/natives/")).isDirectory()))
			;
		else {
			nativeDir = Options.NATIVE_DIR;
			try {
				new NativeLoader(nativeDir).loadNatives();
			} catch (IOException e) {
				Log.error("Error loading natives.", e);
			}
		}
		System.setProperty("org.lwjgl.librarypath", nativeDir.getAbsolutePath());
		System.setProperty("java.library.path", nativeDir.getAbsolutePath());
		FFmpeg.setNativeDir(nativeDir);

		// set the resource paths
		ResourceLoader.addResourceLocation(new FileSystemLocation(new File("./res/")));

		// check if just updated
		if (args.length >= 2)
			Updater.get().setUpdateInfo(args[0], args[1]);

		// check for updates
		Updater.get().getCurrentVersion();  // load this for the main menu
		if (!Options.isUpdaterDisabled()) {
			new Thread() {
				@Override
				public void run() {
					try {
						Updater.get().checkForUpdates();
					} catch (Exception e) {
						Log.warn("Check for updates failed.", e);
					}
				}
			}.start();
		}

		// disable jinput
		Input.disableControllers();

		// start the game
		try {
			// loop until force exit
			while (true) {
				Opsu opsu = new Opsu(OpsuConstants.PROJECT_NAME);
				Container app = new Container(opsu);

				// basic game settings
				Options.setDisplayMode(app);
				String[] icons = { "icon16.png", "icon32.png" };
				app.setIcons(icons);
				app.setForceExit(true);

				app.start();

				// run update if available
				if (Updater.get().getStatus() == Updater.Status.UPDATE_FINAL) {
					close();
					Updater.get().runUpdate();
					break;
				}
			}
		} catch (SlickException e) {
			errorAndExit(e, "An error occurred while creating the game container.", true);
		}
	}

	@Override
	public boolean closeRequested() {
		int id = this.getCurrentStateID();

		// 在游戏相关状态下拦截关闭请求并返回歌曲菜单
		if (id == STATE_GAME || id == STATE_GAMEPAUSEMENU || id == STATE_GAMERANKING) {
			// 在预览位置开始播放音轨
			SongMenu songMenu = (SongMenu) this.getState(Opsu.STATE_SONGMENU);
			if (id == STATE_GAMERANKING) {
				GameData data = ((GameRanking) this.getState(Opsu.STATE_GAMERANKING)).getGameData();
				if (data != null && data.isGameplay())
					songMenu.resetTrackOnLoad();
			} else {
				if (id == STATE_GAME) {
					MusicController.pause();
					MusicController.setPitch(1.0f);
					MusicController.resume();
				} else
					songMenu.resetTrackOnLoad();
			}

			// 重置游戏数据
			if (UI.getCursor().isBeatmapSkinned())
				UI.getCursor().reset();
			songMenu.resetGameDataOnLoad();

			this.enterState(Opsu.STATE_SONGMENU, new EasedFadeOutTransition(), new FadeInTransition());
			return false;
		}

		// 如果有任何下载活动，则显示确认对话框
		if (DownloadList.get().hasActiveDownloads() &&
			UI.showExitConfirmation(DownloadList.EXIT_CONFIRMATION))
			return false;
		if (Updater.get().getStatus() == Updater.Status.UPDATE_DOWNLOADING &&
			UI.showExitConfirmation(Updater.EXIT_CONFIRMATION))
			return false;

		return true;
	}

	/**
	 * 关闭所有资源。
	 */
	public static void close() {
		// 关闭数据库
		DBController.closeConnections();

		// 取消所有下载
		DownloadList.get().cancelAllDownloads();
	}

	/**
	 * Throws an error and exits the application with the given message.
	 * @param e the exception that caused the crash
	 * @param message the message to display
	 * @param report whether to ask to report the error
	 */
	private static void errorAndExit(Throwable e, String message, boolean report) {
		// JARs will not run properly inside directories containing '!'
		// http://bugs.java.com/view_bug.do?bug_id=4523159
		if (Utils.isJarRunning() && Utils.getRunningDirectory() != null &&
			Utils.getRunningDirectory().getAbsolutePath().indexOf('!') != -1)
			ErrorHandler.error(
				"JARs cannot be run from some paths containing the '!' character. " +
				"Please rename the file/directories and try again.\n\n" +
				"Path: " + Utils.getRunningDirectory().getAbsolutePath(),
				null,
				false
			);
		else
			ErrorHandler.error(message, e, report);
		System.exit(1);
	}
}
