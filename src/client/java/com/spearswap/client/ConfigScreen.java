package com.spearswap.client;

import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The settings screen. Every button changes one setting and saves it right away. */
public final class ConfigScreen extends Screen {
	private static final int[] TIMEOUTS = {0, 20, 40, 60, 100, 200, 400};

	public ConfigScreen() {
		super(Component.literal("Spear Swap Settings"));
	}

	private static String onOff(boolean b) {
		return b ? "ON" : "OFF";
	}

	private static String ticks(int t) {
		return t + " tick" + (t == 1 ? "" : "s");
	}

	private void add(int x, int y, int w, Supplier<String> label, String tip, Runnable click) {
		this.addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
			click.run();
			Config.save();
			b.setMessage(Component.literal(label.get()));
		}).pos(x, y).size(w, 20).tooltip(Tooltip.create(Component.literal(tip))).build());
	}

	@Override
	protected void init() {
		int w = 200;
		int gap = 24;
		int left = this.width / 2 - w - 5;
		int right = this.width / 2 + 5;
		int top = Math.max(28, this.height / 2 - 6 * gap / 2 - 22);

		// left column: what the swap does
		add(left, top, w,
				() -> "Spear slot: " + (Config.slot == 0 ? "Auto" : String.valueOf(Config.slot)),
				"Which hotbar slot (1-9) the spear is in. Auto uses the first spear on your hotbar.",
				() -> Config.slot = (Config.slot + 1) % 10);
		add(left, top + gap, w,
				() -> "Mode: " + (Config.mode == Config.MODE_WAIT ? "Wait for use" : Config.mode == Config.MODE_AUTO ? "Auto attack" : "Hold key"),
				"Wait for use: swap, then go back after you attack or use the spear.\nAuto attack: swap, attack by itself, go back.\nHold key: stay on the spear while the key is held.",
				() -> Config.mode = (Config.mode + 1) % 3);
		add(left, top + gap * 2, w,
				() -> "Auto attack delay: " + ticks(Config.attackDelay),
				"Auto attack mode only. How long to wait after the swap before attacking. 20 ticks = 1 second.",
				() -> Config.attackDelay = (Config.attackDelay + 1) % 11);
		add(left, top + gap * 3, w,
				() -> "Swap back delay: " + ticks(Config.returnDelay),
				"How long to wait after you used the spear before going back to your old slot.",
				() -> Config.returnDelay = (Config.returnDelay + 1) % 21);
		add(left, top + gap * 4, w,
				() -> "Time limit: " + (Config.timeout == 0 ? "Off" : ticks(Config.timeout)),
				"Swap back by itself after this long, even if you did nothing.",
				() -> {
					int i = 0;
					for (int k = 0; k < TIMEOUTS.length; k++) if (TIMEOUTS[k] == Config.timeout) i = k;
					Config.timeout = TIMEOUTS[(i + 1) % TIMEOUTS.length];
				});
		add(left, top + gap * 5, w,
				() -> "Needs a spear in the slot: " + onOff(Config.requireSpear),
				"ON: do nothing unless the chosen slot really holds a spear. OFF: swap to that slot whatever is in it.",
				() -> Config.requireSpear = !Config.requireSpear);

		// right column: how it behaves
		add(right, top, w,
				() -> "Go back to old slot: " + onOff(Config.returnToOriginal),
				"ON: after the swap, select the slot you were on before.",
				() -> Config.returnToOriginal = !Config.returnToOriginal);
		add(right, top + gap, w,
				() -> "Press key again to cancel: " + onOff(Config.pressAgainCancels),
				"ON: pressing the activation key while swapped goes back right away.",
				() -> Config.pressAgainCancels = !Config.pressAgainCancels);
		add(right, top + gap * 2, w,
				() -> "Left click counts as use: " + onOff(Config.leftClickCounts),
				"Wait for use mode: a left click (jab) counts as using the spear.",
				() -> Config.leftClickCounts = !Config.leftClickCounts);
		add(right, top + gap * 3, w,
				() -> "Right click counts as use: " + onOff(Config.rightClickCounts),
				"Wait for use mode: holding right click (charge) counts as using the spear.",
				() -> Config.rightClickCounts = !Config.rightClickCounts);
		add(right, top + gap * 4, w,
				() -> "Stop if I change slot: " + onOff(Config.stopIfIChangeSlot),
				"ON: if you press a hotbar number yourself while swapped, the mod lets go and does not move you back.",
				() -> Config.stopIfIChangeSlot = !Config.stopIfIChangeSlot);
		add(right, top + gap * 5, w,
				() -> "Messages: " + onOff(Config.messages),
				"Show a short message above the hotbar when it swaps.",
				() -> Config.messages = !Config.messages);

		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.pos(this.width / 2 - 100, top + gap * 6 + 8)
				.size(200, 20)
				.build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		this.extractBackground(graphics, mouseX, mouseY, delta);
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		String title = "Spear Swap Settings";
		int tw = this.font.width(Component.literal(title));
		graphics.text(this.font, title, this.width / 2 - tw / 2, 12, 0xFFFFFFFF);
	}
}
