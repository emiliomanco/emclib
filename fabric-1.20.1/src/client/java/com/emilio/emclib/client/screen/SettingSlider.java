package com.emilio.emclib.client.screen;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** A slider for an options list whose whole text is up to the caller. It works on the handle's place, 0 to 1, so any scale fits. */
public final class SettingSlider extends AbstractSliderButton {
	private final DoubleFunction<Component> text;
	private final DoubleConsumer setter;

	/** @param text what the slider says with the handle at a place from 0 to 1 */
	public SettingSlider(int width, double place, boolean editable, DoubleFunction<Component> text, DoubleConsumer setter) {
		super(0, 0, width, 20, CommonComponents.EMPTY, Math.max(0.0, Math.min(1.0, place)));
		this.text = text;
		this.setter = setter;
		this.active = editable;
		this.updateMessage();
	}

	/** Whole numbers from min to max (both included), {@code step} apart. A value off the steps shows as it is until the slider moves. */
	public static SettingSlider ofInt(int width, int value, int min, int max, int step, boolean editable, IntFunction<Component> text, IntConsumer setter) {
		int[] now = {value};
		return new SettingSlider(width, max <= min ? 0.0 : (value - min) / (double) (max - min), editable, place -> text.apply(now[0]), place -> {
			now[0] = at(place, min, max, step);
			setter.accept(now[0]);
		});
	}

	private static int at(double place, int min, int max, int step) {
		return Math.min(max, min + (int) Math.round(place * (max - min) / step) * step);
	}

	@Override
	protected void updateMessage() {
		this.setMessage(this.text.apply(this.value));
	}

	@Override
	protected void applyValue() {
		this.setter.accept(this.value);
	}
}
