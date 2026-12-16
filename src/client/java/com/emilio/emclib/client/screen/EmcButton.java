package com.emilio.emclib.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** The single "EMC" button EMCLib puts in Options, left of the Accessibility row. Opens {@link EmcScreen}. */
public final class EmcButton extends Button.Plain {
	private static final int SIZE = 24;
	private final Screen screen;

	private EmcButton(Screen screen) {
		super(0, 0, SIZE, 20, Component.literal("EMC"), button -> Minecraft.getInstance().gui.setScreen(new EmcScreen(screen)), DEFAULT_NARRATION);
		this.screen = screen;
		place();
	}

	/** Called by the loader glue after a screen is built. */
	public static void addTo(Screen screen, Consumer<AbstractWidget> add) {
		if (!(screen instanceof OptionsScreen) || !ClientRows.any()) {
			return;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof EmcButton) {
				return;
			}
		}
		add.accept(new EmcButton(screen));
	}

	// Options only rearranges its layout on resize, so the button follows its anchor every frame.
	private void place() {
		AbstractWidget anchor = find(this.screen, "options.accessibility");
		if (anchor == null) {
			setPosition(5, 5);
			return;
		}
		int left = anchor.getX();
		for (GuiEventListener child : this.screen.children()) {
			if (child instanceof AbstractWidget widget && widget != this && widget.getY() == anchor.getY() && widget.getX() < left) {
				left = widget.getX();
			}
		}
		setPosition(left - 4 - SIZE, anchor.getY());
	}

	private static @Nullable AbstractWidget find(Screen screen, String key) {
		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
				return widget;
			}
		}
		return null;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		place();
		super.extractContents(graphics, mouseX, mouseY, partialTick);
	}
}
