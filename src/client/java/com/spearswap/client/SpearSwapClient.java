package com.spearswap.client;

import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

public class SpearSwapClient implements ClientModInitializer {
	private static KeyMapping activateKey;
	private static KeyMapping settingsKey;

	// ---- the swap that is running right now
	private static boolean active;
	private static int originalSlot;
	private static int spearSlot;
	private static int ticksActive;
	private static boolean attacked;     // auto mode: the attack was sent
	private static int attackWait;       // auto mode: ticks until the attack
	private static boolean used;         // you used the spear (wait mode) or it attacked (auto mode)
	private static int sinceUse;         // ticks since the last sign of use

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("spearswap", "main"));

		// Default activation key is R, default settings key is not set. Change both in Options > Controls > Key Binds.
		activateKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.spearswap.activate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
		settingsKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.spearswap.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (settingsKey.consumeClick()) {
				client.gui.setScreen(new ConfigScreen());
			}
			while (activateKey.consumeClick()) {
				if (client.player != null) onActivate(client);
			}
			if (active) tick(client);
		});
	}

	// ------------------------------------------------------------------ hotbar helpers

	private static Object inventory(Minecraft c) {
		return Refl.call(c.player, "getInventory");
	}

	private static int selected(Minecraft c) {
		Object inv = inventory(c);
		Object s = Refl.call(inv, "getSelectedSlot");
		if (s instanceof Integer i) return i;
		Object f = Refl.field(inv, "selected");
		return f instanceof Integer i ? i : -1;
	}

	private static void select(Minecraft c, int slot) {
		Object inv = inventory(c);
		Refl.call(inv, "setSelectedSlot", slot);
		if (selected(c) != slot) {
			Refl.setField(inv, "selected", slot);   // older name of the same thing
		}
	}

	private static boolean isSpear(Minecraft c, int slot) {
		Object stack = Refl.call(inventory(c), "getItem", slot);
		Object id = Refl.call(stack, "getDescriptionId");
		return id instanceof String s && s.toLowerCase(Locale.ROOT).contains("spear");
	}

	/** The hotbar slot (0-8) to swap to, or -1 if there is none. */
	private static int pickSlot(Minecraft c) {
		if (Config.slot >= 1) {
			int s = Config.slot - 1;
			return (!Config.requireSpear || isSpear(c, s)) ? s : -1;
		}
		for (int i = 0; i < 9; i++) {
			if (isSpear(c, i)) return i;
		}
		return -1;
	}

	private static void message(Minecraft c, String text) {
		if (Config.messages && c.player != null) {
			Refl.call(c.player, "displayClientMessage", Component.literal(text), true);
		}
	}

	private static boolean down(Object keyMapping) {
		return keyMapping instanceof KeyMapping k && k.isDown();
	}

	// ------------------------------------------------------------------ the swap

	private static void onActivate(Minecraft c) {
		if (active) {
			if (Config.pressAgainCancels && Config.mode != Config.MODE_HOLD) restore(c, "Swapped back");
			return;
		}

		int target = pickSlot(c);
		if (target < 0) {
			message(c, Config.slot >= 1 ? "Spear Swap: no spear in hotbar slot " + Config.slot : "Spear Swap: no spear on your hotbar");
			return;
		}

		originalSlot = selected(c);
		spearSlot = target;
		select(c, spearSlot);

		active = true;
		ticksActive = 0;
		attacked = false;
		used = false;
		sinceUse = 0;
		attackWait = Config.attackDelay;

		if (Config.mode == Config.MODE_AUTO && attackWait <= 0) {
			doAttack(c);      // same tick as the swap: this is the real attribute swap
		}
		message(c, "Spear Swap: slot " + (spearSlot + 1));
	}

	private static void doAttack(Minecraft c) {
		if (!Refl.hasMethod(c, "startAttack")) {
			message(c, "Spear Swap: automatic attack is not available in this game version");
		} else {
			Refl.call(c, "startAttack");
		}
		attacked = true;
		used = true;
		sinceUse = 0;
	}

	private static void tick(Minecraft c) {
		if (c.player == null) {
			active = false;
			return;
		}
		ticksActive++;

		// you pressed a hotbar number yourself: stop controlling the hotbar
		if (Config.stopIfIChangeSlot && selected(c) != spearSlot) {
			active = false;
			message(c, "Spear Swap: stopped, you changed slot");
			return;
		}

		if (Config.mode == Config.MODE_HOLD) {
			if (!activateKey.isDown()) restore(c, "Swapped back");
			return;
		}

		if (Config.mode == Config.MODE_AUTO) {
			if (!attacked) {
				if (attackWait <= 0) doAttack(c);
				else attackWait--;
			} else {
				sinceUse++;
			}
		} else {
			Object options = Refl.field(c, "options");
			boolean busy = false;
			if (Config.leftClickCounts && down(Refl.field(options, "keyAttack"))) busy = true;
			if (Config.rightClickCounts && (down(Refl.field(options, "keyUse")) || Refl.call(c.player, "isUsingItem") == Boolean.TRUE)) busy = true;
			if (busy) {
				used = true;
				sinceUse = 0;
			} else if (used) {
				sinceUse++;
			}
		}

		if (used && sinceUse >= Config.returnDelay) {
			restore(c, "Swapped back");
			return;
		}
		if (Config.timeout > 0 && ticksActive >= Config.timeout) {
			restore(c, "Spear Swap: timed out, swapped back");
		}
	}

	private static void restore(Minecraft c, String text) {
		if (Config.returnToOriginal && c.player != null) {
			select(c, originalSlot);
		}
		active = false;
		if (text != null) message(c, text.startsWith("Spear Swap") ? text : "Spear Swap: " + text.toLowerCase(Locale.ROOT));
	}
}
