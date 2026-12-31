package com.hudclock.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Client entrypoint for the Digital HUD Clock mod.
 */
public class HudClockClient implements ClientModInitializer {
	public static final String MOD_ID = "hudclock";

	private static ClockConfig config;
	private static KeyMapping openConfigKey;
	private static boolean openConfigRequested;

	public static ClockConfig getConfig() {
		if (config == null) {
			config = ClockConfig.load();
		}
		return config;
	}

	@Override
	public void onInitializeClient() {
		config = ClockConfig.load();

		KeyMapping.Category category = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "category")
		);
		openConfigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.hudclock.open_config",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_O,
			category
		));

		HudElementRegistry.attachElementBefore(
			VanillaHudElements.CHAT,
			Identifier.fromNamespaceAndPath(MOD_ID, "digital_clock"),
			HudClockClient::renderHudClock
		);

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommands.literal("hudclock").executes(context -> {
				openConfigRequested = true;
				return 1;
			}))
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openConfigKey.consumeClick()) {
				openConfigRequested = true;
			}
			if (openConfigRequested) {
				openConfigRequested = false;
				if (client.player != null && !(client.gui.screen() instanceof ClockConfigScreen)) {
					client.gui.setScreen(new ClockConfigScreen(config));
				}
			}
		});
	}

	private static void renderHudClock(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (!config.enabled) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		if (client.gui.screen() instanceof ClockConfigScreen) {
			return;
		}

		String timeText = ClockRenderer.format12HourTime(client.level.getOverworldClockTime());
		boolean canSleep = ClockRenderer.canSleepNow(client.level, client.player);

		int screenWidth = client.getWindow().getGuiScaledWidth();
		int screenHeight = client.getWindow().getGuiScaledHeight();
		int x = ClockRenderer.computeX(config, screenWidth, client.font, timeText);
		int y = ClockRenderer.computeY(config, screenHeight, client.font);

		ClockRenderer.renderClock(
			graphics,
			client.font,
			timeText,
			x,
			y,
			config.scale,
			canSleep,
			config.getNightBlueColor()
		);
	}
}
