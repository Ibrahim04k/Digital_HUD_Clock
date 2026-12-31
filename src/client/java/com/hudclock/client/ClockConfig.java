package com.hudclock.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent client configuration for the Digital HUD Clock mod.
 */
public final class ClockConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("hudclock");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("hudclock.json");

	public static final float[] SCALE_PRESETS = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};
	public static final int[] NIGHT_COLORS = {
		0xFF2B52A8, // Classic Minecraft night sky / clock blue
		0xFF1A357A, // Deep midnight blue
		0xFF4270DB  // Bright night blue
	};
	public static final String[] NIGHT_COLOR_KEYS = {
		"screen.hudclock.color.classic",
		"screen.hudclock.color.midnight",
		"screen.hudclock.color.bright"
	};

	public boolean enabled = true;
	public double xRatio = 0.015;
	public double yRatio = 0.02;
	public float scale = 1.0f;
	public int nightColorIndex = 0;

	public void resetPositionAndStyle() {
		this.enabled = true;
		this.xRatio = 0.015;
		this.yRatio = 0.02;
		this.scale = 1.0f;
		this.nightColorIndex = 0;
	}

	public int getNightBlueColor() {
		int idx = Math.floorMod(nightColorIndex, NIGHT_COLORS.length);
		return NIGHT_COLORS[idx];
	}

	public String getNightColorTranslationKey() {
		int idx = Math.floorMod(nightColorIndex, NIGHT_COLOR_KEYS.length);
		return NIGHT_COLOR_KEYS[idx];
	}

	public void cycleScale() {
		for (int i = 0; i < SCALE_PRESETS.length; i++) {
			if (Math.abs(SCALE_PRESETS[i] - scale) < 0.05f) {
				scale = SCALE_PRESETS[(i + 1) % SCALE_PRESETS.length];
				return;
			}
		}
		scale = 1.0f;
	}

	public void cycleNightColor() {
		nightColorIndex = (nightColorIndex + 1) % NIGHT_COLORS.length;
	}

	public void clamp() {
		xRatio = Math.clamp(xRatio, 0.0, 1.0);
		yRatio = Math.clamp(yRatio, 0.0, 1.0);
		scale = Math.clamp(scale, 0.5f, 3.0f);
		nightColorIndex = Math.floorMod(nightColorIndex, NIGHT_COLORS.length);
	}

	public static ClockConfig load() {
		if (Files.exists(CONFIG_PATH)) {
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
				ClockConfig loaded = GSON.fromJson(reader, ClockConfig.class);
				if (loaded != null) {
					loaded.clamp();
					return loaded;
				}
			} catch (IOException | JsonSyntaxException e) {
				LOGGER.warn("Failed to read hudclock.json, using defaults", e);
			}
		}
		ClockConfig defaults = new ClockConfig();
		defaults.save();
		return defaults;
	}

	public void save() {
		clamp();
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			LOGGER.warn("Failed to save hudclock.json", e);
		}
	}
}
