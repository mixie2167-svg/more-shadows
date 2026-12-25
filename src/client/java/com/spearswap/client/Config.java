package com.spearswap.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** All settings. Saved to config/spearswap.properties, you can also change them in the settings screen. */
final class Config {
	private Config() {
	}

	static final int MODE_WAIT = 0;     // swap, then go back after you used the spear
	static final int MODE_AUTO = 1;     // swap, attack by itself, go back
	static final int MODE_HOLD = 2;     // swap while the key is held, go back when you let go

	/** 0 = auto (first spear on the hotbar), 1..9 = that hotbar slot */
	static int slot = 0;
	static int mode = MODE_WAIT;
	/** ticks to wait before the automatic attack (auto mode). 20 ticks = 1 second */
	static int attackDelay = 0;
	/** ticks to wait after you used the spear before swapping back */
	static int returnDelay = 1;
	/** swap back by itself after this many ticks even if you did nothing. 0 = never */
	static int timeout = 60;
	static boolean requireSpear = true;
	static boolean returnToOriginal = true;
	static boolean pressAgainCancels = true;
	static boolean leftClickCounts = true;
	static boolean rightClickCounts = true;
	static boolean stopIfIChangeSlot = true;
	static boolean messages = true;

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("spearswap.properties");
	}

	static void load() {
		Path p = file();
		if (!Files.exists(p)) {
			save();
			return;
		}
		Properties props = new Properties();
		try (InputStream in = Files.newInputStream(p)) {
			props.load(in);
		} catch (IOException e) {
			return;
		}
		slot = clamp(intOf(props, "slot", slot), 0, 9);
		mode = clamp(intOf(props, "mode", mode), 0, 2);
		attackDelay = clamp(intOf(props, "attackDelay", attackDelay), 0, 20);
		returnDelay = clamp(intOf(props, "returnDelay", returnDelay), 0, 40);
		timeout = clamp(intOf(props, "timeout", timeout), 0, 600);
		requireSpear = boolOf(props, "requireSpear", requireSpear);
		returnToOriginal = boolOf(props, "returnToOriginal", returnToOriginal);
		pressAgainCancels = boolOf(props, "pressAgainCancels", pressAgainCancels);
		leftClickCounts = boolOf(props, "leftClickCounts", leftClickCounts);
		rightClickCounts = boolOf(props, "rightClickCounts", rightClickCounts);
		stopIfIChangeSlot = boolOf(props, "stopIfIChangeSlot", stopIfIChangeSlot);
		messages = boolOf(props, "messages", messages);
	}

	static void save() {
		Properties props = new Properties();
		props.setProperty("slot", String.valueOf(slot));
		props.setProperty("mode", String.valueOf(mode));
		props.setProperty("attackDelay", String.valueOf(attackDelay));
		props.setProperty("returnDelay", String.valueOf(returnDelay));
		props.setProperty("timeout", String.valueOf(timeout));
		props.setProperty("requireSpear", String.valueOf(requireSpear));
		props.setProperty("returnToOriginal", String.valueOf(returnToOriginal));
		props.setProperty("pressAgainCancels", String.valueOf(pressAgainCancels));
		props.setProperty("leftClickCounts", String.valueOf(leftClickCounts));
		props.setProperty("rightClickCounts", String.valueOf(rightClickCounts));
		props.setProperty("stopIfIChangeSlot", String.valueOf(stopIfIChangeSlot));
		props.setProperty("messages", String.valueOf(messages));
		try (OutputStream out = Files.newOutputStream(file())) {
			props.store(out, "Spear Swap settings. slot: 0 = auto, 1-9 = hotbar slot. mode: 0 = wait for use, 1 = auto attack, 2 = hold key");
		} catch (IOException ignored) {
			// nothing we can do, the settings just won't be saved
		}
	}

	private static int intOf(Properties p, String key, int def) {
		try {
			return Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}

	private static boolean boolOf(Properties p, String key, boolean def) {
		String v = p.getProperty(key);
		return v == null ? def : Boolean.parseBoolean(v.trim());
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
