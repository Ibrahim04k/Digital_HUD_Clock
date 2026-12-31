package com.hudclock.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Interactive screen for dragging the HUD clock anywhere on screen and adjusting its style.
 */
public class ClockConfigScreen extends Screen {
	private static final int PREVIEW_HIT_PADDING = 8;
	private static final int CENTER_GUIDE_THRESHOLD_PX = 3;
	private static final long PREVIEW_DAY_TICKS = 3000L;    // 9:00 AM
	private static final long PREVIEW_NIGHT_TICKS = 14000L; // 8:00 PM

	private final ClockConfig config;
	private final Screen parent;
	private boolean previewNightMode;
	private boolean draggingClock;
	private double dragOffsetX;
	private double dragOffsetY;

	private Button enabledButton;
	private Button previewModeButton;
	private Button scaleButton;
	private Button colorButton;

	public ClockConfigScreen(ClockConfig config) {
		this(config, null);
	}

	public ClockConfigScreen(ClockConfig config, Screen parent) {
		super(Component.translatable("screen.hudclock.title"));
		this.config = config;
		this.parent = parent;
		this.previewNightMode = false;
	}

	@Override
	protected void init() {
		if (this.minecraft != null && this.minecraft.level != null && this.minecraft.player != null) {
			this.previewNightMode = ClockRenderer.canSleepNow(this.minecraft.level, this.minecraft.player);
		}

		int centerX = this.width / 2;
		int startY = Math.max(56, this.height / 2 - 36);
		int btnWidth = 140;
		int btnHeight = 20;
		int gap = 6;

		this.enabledButton = this.addRenderableWidget(
			Button.builder(getEnabledLabel(), btn -> {
				config.enabled = !config.enabled;
				btn.setMessage(getEnabledLabel());
			}).bounds(centerX - btnWidth - gap / 2, startY, btnWidth, btnHeight).build()
		);

		this.previewModeButton = this.addRenderableWidget(
			Button.builder(getPreviewModeLabel(), btn -> {
				previewNightMode = !previewNightMode;
				btn.setMessage(getPreviewModeLabel());
			}).bounds(centerX + gap / 2, startY, btnWidth, btnHeight).build()
		);

		this.scaleButton = this.addRenderableWidget(
			Button.builder(getScaleLabel(), btn -> {
				config.cycleScale();
				btn.setMessage(getScaleLabel());
			}).bounds(centerX - btnWidth - gap / 2, startY + 24, btnWidth, btnHeight).build()
		);

		this.colorButton = this.addRenderableWidget(
			Button.builder(getColorLabel(), btn -> {
				config.cycleNightColor();
				btn.setMessage(getColorLabel());
			}).bounds(centerX + gap / 2, startY + 24, btnWidth, btnHeight).build()
		);

		int bottomY = startY + 52;
		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.hudclock.reset"), btn -> {
				config.resetPositionAndStyle();
				refreshButtonLabels();
			}).bounds(centerX - btnWidth - gap / 2, bottomY, btnWidth, btnHeight).build()
		);
		this.addRenderableWidget(
			Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
				.bounds(centerX + gap / 2, bottomY, btnWidth, btnHeight).build()
		);
	}

	private void refreshButtonLabels() {
		if (enabledButton != null) enabledButton.setMessage(getEnabledLabel());
		if (previewModeButton != null) previewModeButton.setMessage(getPreviewModeLabel());
		if (scaleButton != null) scaleButton.setMessage(getScaleLabel());
		if (colorButton != null) colorButton.setMessage(getColorLabel());
	}

	private Component getEnabledLabel() {
		return Component.translatable(config.enabled ? "screen.hudclock.enabled.on" : "screen.hudclock.enabled.off");
	}

	private Component getPreviewModeLabel() {
		return Component.translatable(previewNightMode ? "screen.hudclock.preview.night" : "screen.hudclock.preview.day");
	}

	private Component getScaleLabel() {
		return Component.translatable("screen.hudclock.scale", String.format(Locale.ROOT, "%.2fx", config.scale));
	}

	private Component getColorLabel() {
		return Component.translatable("screen.hudclock.color", Component.translatable(config.getNightColorTranslationKey()));
	}

	private String getPreviewClockText() {
		if (this.minecraft != null && this.minecraft.level != null) {
			return ClockRenderer.format12HourTime(this.minecraft.level.getOverworldClockTime());
		}
		return ClockRenderer.format12HourTime(previewNightMode ? PREVIEW_NIGHT_TICKS : PREVIEW_DAY_TICKS);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (this.minecraft != null && this.minecraft.level != null) {
			graphics.fill(0, 0, this.width, this.height, 0x66000000);
		} else {
			super.extractBackground(graphics, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		int centerX = this.width / 2;
		int headerY = Math.max(24, this.height / 2 - 66);
		graphics.centeredText(this.font, this.title, centerX, headerY, 0xFFFFFFFF);
		graphics.centeredText(this.font, Component.translatable("screen.hudclock.hint"), centerX, headerY + 12, 0xFFD0D0D0);

		String previewText = getPreviewClockText();
		int clockX = ClockRenderer.computeX(config, this.width, this.font, previewText);
		int clockY = ClockRenderer.computeY(config, this.height, this.font);
		int clockW = ClockRenderer.getScaledWidth(this.font, previewText, config.scale);
		int clockH = ClockRenderer.getScaledHeight(this.font, config.scale);

		if (this.draggingClock) {
			int clockCenterX = clockX + clockW / 2;
			int clockCenterY = clockY + clockH / 2;
			if (Math.abs(clockCenterX - this.width / 2) <= CENTER_GUIDE_THRESHOLD_PX) {
				graphics.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x5555FF55);
			}
			if (Math.abs(clockCenterY - this.height / 2) <= CENTER_GUIDE_THRESHOLD_PX) {
				graphics.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x5555FF55);
			}
		}

		boolean hovered = isInsidePreview(mouseX, mouseY, clockX, clockY, clockW, clockH);
		int boxX1 = clockX - 4;
		int boxY1 = clockY - 4;
		int boxX2 = clockX + clockW + 4;
		int boxY2 = clockY + clockH + 4;

		if (draggingClock || hovered) {
			int borderColor = draggingClock ? 0xFF55FF55 : 0xFFFFFFFF;
			graphics.fill(boxX1, boxY1, boxX2, boxY2, 0x55000000);
			graphics.outline(boxX1, boxY1, boxX2 - boxX1, boxY2 - boxY1, borderColor);
		} else {
			graphics.fill(boxX1, boxY1, boxX2, boxY2, 0x28000000);
			graphics.outline(boxX1, boxY1, boxX2 - boxX1, boxY2 - boxY1, 0x88FFFFFF);
		}

		ClockRenderer.renderClock(
			graphics,
			this.font,
			previewText,
			clockX,
			clockY,
			config.scale,
			previewNightMode,
			config.getNightBlueColor()
		);

		if (draggingClock) {
			String coords = clockX + ", " + clockY;
			int coordsW = this.font.width(coords);
			int labelX = Math.clamp(clockX, 4, Math.max(4, this.width - coordsW - 4));
			int labelY = (boxY2 + 12 <= this.height) ? (boxY2 + 3) : Math.max(4, boxY1 - 11);
			graphics.text(this.font, coords, labelX, labelY, 0xFFAAFFAA, true);
		}
	}

	private static boolean isInsidePreview(double mouseX, double mouseY, int clockX, int clockY, int clockW, int clockH) {
		return mouseX >= clockX - PREVIEW_HIT_PADDING
			&& mouseX <= clockX + clockW + PREVIEW_HIT_PADDING
			&& mouseY >= clockY - PREVIEW_HIT_PADDING
			&& mouseY <= clockY + clockH + PREVIEW_HIT_PADDING;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			String previewText = getPreviewClockText();
			int clockX = ClockRenderer.computeX(config, this.width, this.font, previewText);
			int clockY = ClockRenderer.computeY(config, this.height, this.font);
			int clockW = ClockRenderer.getScaledWidth(this.font, previewText, config.scale);
			int clockH = ClockRenderer.getScaledHeight(this.font, config.scale);

			if (isInsidePreview(event.x(), event.y(), clockX, clockY, clockW, clockH)) {
				this.draggingClock = true;
				this.setDragging(true);
				this.dragOffsetX = event.x() - clockX;
				this.dragOffsetY = event.y() - clockY;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (this.draggingClock && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			String previewText = getPreviewClockText();
			int targetX = (int) Math.round(event.x() - this.dragOffsetX);
			int targetY = (int) Math.round(event.y() - this.dragOffsetY);
			ClockRenderer.updateRatiosFromPixels(config, targetX, targetY, this.width, this.height, this.font, previewText);
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.draggingClock && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.draggingClock = false;
			this.setDragging(false);
			config.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int step = 2;
		int dx = 0;
		int dy = 0;
		switch (event.key()) {
			case InputConstants.KEY_LEFT -> dx = -step;
			case InputConstants.KEY_RIGHT -> dx = step;
			case InputConstants.KEY_UP -> dy = -step;
			case InputConstants.KEY_DOWN -> dy = step;
			default -> {
				return super.keyPressed(event);
			}
		}
		String previewText = getPreviewClockText();
		int x = ClockRenderer.computeX(config, this.width, this.font, previewText) + dx;
		int y = ClockRenderer.computeY(config, this.height, this.font) + dy;
		ClockRenderer.updateRatiosFromPixels(config, x, y, this.width, this.height, this.font, previewText);
		return true;
	}

	@Override
	public void removed() {
		this.draggingClock = false;
		this.setDragging(false);
		config.save();
		super.removed();
	}

	@Override
	public void onClose() {
		config.save();
		if (this.parent != null && this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
			return;
		}
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
