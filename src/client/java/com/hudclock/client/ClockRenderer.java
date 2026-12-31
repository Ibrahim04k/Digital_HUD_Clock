package com.hudclock.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;

/**
 * Shared formatting, sleep-state detection, layout, and rendering helpers for the HUD clock.
 */
public final class ClockRenderer {
	public static final int DAY_TEXT_COLOR = 0xFFFFFFFF;
	public static final int NIGHT_OUTLINE_COLOR = 0xFFFFFFFF;
	private static final long TICKS_PER_DAY = 24000L;
	private static final long DAWN_OFFSET_TICKS = 6000L;

	private ClockRenderer() {
	}

	/**
	 * Formats Minecraft world ticks into a 12-hour digital clock string (e.g. "6:00 AM", "8:45 PM").
	 */
	public static String format12HourTime(long overworldTicks) {
		long dayTicks = Math.floorMod(overworldTicks, TICKS_PER_DAY);
		long shiftedTicks = Math.floorMod(dayTicks + DAWN_OFFSET_TICKS, TICKS_PER_DAY);
		int totalMinutes = (int) ((shiftedTicks * 1440L) / TICKS_PER_DAY);
		int hour24 = (totalMinutes / 60) % 24;
		int minute = totalMinutes % 60;
		boolean isPm = hour24 >= 12;
		int hour12 = hour24 % 12;
		if (hour12 == 0) {
			hour12 = 12;
		}
		return hour12 + ":" + (minute < 10 ? "0" + minute : String.valueOf(minute)) + (isPm ? " PM" : " AM");
	}

	/**
	 * Checks whether the player can currently sleep in a bed using Minecraft 26.3's native BedRule.
	 */
	public static boolean canSleepNow(ClientLevel level, LocalPlayer player) {
		if (level == null || player == null) {
			return false;
		}
		BedRule bedRule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, player.position());
		return bedRule != null && bedRule.canSleep(level);
	}

	public static int getScaledWidth(Font font, String text, float scale) {
		return Math.max(1, Math.round(font.width(text) * scale));
	}

	public static int getScaledHeight(Font font, float scale) {
		return Math.max(1, Math.round(font.lineHeight * scale));
	}

	public static int getPadding(float scale) {
		return Math.max(2, (int) Math.ceil(scale));
	}

	public static int computeX(ClockConfig config, int screenWidth, Font font, String text) {
		int pad = getPadding(config.scale);
		int scaledWidth = getScaledWidth(font, text, config.scale);
		int maxX = Math.max(pad, screenWidth - scaledWidth - pad);
		return pad + (int) Math.round(Math.clamp(config.xRatio, 0.0, 1.0) * (maxX - pad));
	}

	public static int computeY(ClockConfig config, int screenHeight, Font font) {
		int pad = getPadding(config.scale);
		int scaledHeight = getScaledHeight(font, config.scale);
		int maxY = Math.max(pad, screenHeight - scaledHeight - pad);
		return pad + (int) Math.round(Math.clamp(config.yRatio, 0.0, 1.0) * (maxY - pad));
	}

	public static void updateRatiosFromPixels(ClockConfig config, int x, int y, int screenWidth, int screenHeight, Font font, String text) {
		int pad = getPadding(config.scale);
		int scaledWidth = getScaledWidth(font, text, config.scale);
		int scaledHeight = getScaledHeight(font, config.scale);
		int maxX = Math.max(pad, screenWidth - scaledWidth - pad);
		int maxY = Math.max(pad, screenHeight - scaledHeight - pad);

		config.xRatio = (maxX > pad) ? Math.clamp((x - pad) / (double) (maxX - pad), 0.0, 1.0) : 0.0;
		config.yRatio = (maxY > pad) ? Math.clamp((y - pad) / (double) (maxY - pad), 0.0, 1.0) : 0.0;
	}

	/**
	 * Renders the digital clock text using the game's font.
	 * During daytime, draws standard crisp white text with drop shadow.
	 * When night/sleepable, draws night-blue text surrounded by an 8-way 1px white outline.
	 */
	public static void renderClock(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, float scale, boolean canSleep, int nightBlueColor) {
		graphics.pose().pushMatrix();
		graphics.pose().translate((float) x, (float) y);
		graphics.pose().scale(scale, scale);

		if (canSleep) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					if (dx == 0 && dy == 0) {
						continue;
					}
					graphics.text(font, text, dx, dy, NIGHT_OUTLINE_COLOR, false);
				}
			}
			graphics.text(font, text, 0, 0, nightBlueColor | 0xFF000000, false);
		} else {
			graphics.text(font, text, 0, 0, DAY_TEXT_COLOR, true);
		}

		graphics.pose().popMatrix();
	}
}
