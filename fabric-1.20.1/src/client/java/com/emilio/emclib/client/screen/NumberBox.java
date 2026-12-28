package com.emilio.emclib.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

/** A caption with a typed number next to it, in one row of an options list. Bad input turns red and is not kept. */
public final class NumberBox extends AbstractWidget {
	private final Font font;
	private final EditBox box;
	/** Shown after the number, e.g. "Blocks". */
	private Component unit = Component.empty();

	public NumberBox(Font font, int width, Component label, double value, boolean decimals, double min, boolean editable, DoubleConsumer setter) {
		this(font, width, label, value, decimals, min, Double.POSITIVE_INFINITY, editable, setter);
	}

	/** Only numbers from min to max (both included) are kept. */
	public NumberBox(Font font, int width, Component label, double value, boolean decimals, double min, double max, boolean editable,
			DoubleConsumer setter) {
		super(0, 0, width, 20, label);
		this.font = font;
		this.box = new EditBox(font, 0, 0, 60, 20, label);
		this.box.setMaxLength(12);
		this.box.setValue(format(value, decimals));
		this.box.setEditable(editable);
		this.box.setResponder(text -> {
			Double parsed = parse(text, decimals, min, max);
			this.box.setTextColor(parsed == null ? 0xFFFF5555 : 0xFFE0E0E0);
			if (parsed != null) {
				setter.accept(parsed);
			}
		});
		this.active = editable;
		place();
	}

	/** Whole numbers from min to max (both included). */
	public static NumberBox ofInt(Font font, int width, Component label, int value, int min, int max, boolean editable, IntConsumer setter) {
		return new NumberBox(font, width, label, value, false, min, max, editable, v -> setter.accept((int) v));
	}

	public NumberBox unit(Component unit) {
		this.unit = unit;
		return this;
	}

	public static String format(double value, boolean decimals) {
		if (!decimals || value == Math.rint(value)) {
			return Long.toString(Math.round(value));
		}
		return Double.toString(value);
	}

	private static Double parse(String text, boolean decimals, double min, double max) {
		try {
			double value = decimals ? Double.parseDouble(text.trim().replace(',', '.')) : Integer.parseInt(text.trim());
			return Double.isFinite(value) && value >= min && value <= max ? value : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private void place() {
		int labelWidth = Math.min(this.getWidth() - 40, this.font.width(this.getMessage()) + 10);
		this.box.setX(this.getX() + labelWidth);
		this.box.setY(this.getY());
		this.box.setWidth(this.getWidth() - labelWidth);
	}

	@Override
	public void setX(int x) {
		super.setX(x);
		place();
	}

	@Override
	public void setY(int y) {
		super.setY(y);
		place();
	}

	@Override
	public void setWidth(int width) {
		super.setWidth(width);
		place();
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float a) {
		place();
		int color = this.active ? 0xFFFFFFFF : 0xFFA0A0A0;
		int left = this.getX() + 2, right = this.box.getX() - 4;
		if (this.font.width(this.getMessage()) <= right - left) {
			graphics.drawString(this.font, this.getMessage(), left, this.getY() + 6, color, true);
		} else {
			// Too long for the row: it scrolls like the text of a button instead of running under the box.
			renderScrollingString(graphics, this.font, this.getMessage(), left, this.getY(), right, this.getY() + 20, color);
		}
		this.box.render(graphics, mouseX, mouseY, a);
		if (!this.unit.getString().isEmpty()) {
			int x = this.box.getX() + 4 + this.font.width(this.box.getValue()) + 4;
			graphics.drawString(this.font, this.unit, x, this.getY() + 6, 0xFF909090, false);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		place();
		boolean hit = this.box.mouseClicked(mouseX, mouseY, button);
		this.box.setFocused(hit);
		return hit;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		return this.box.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		return this.box.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		return this.box.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char c, int modifiers) {
		return this.box.charTyped(c, modifiers);
	}

	@Override
	public void setFocused(boolean focused) {
		super.setFocused(focused);
		this.box.setFocused(focused);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
