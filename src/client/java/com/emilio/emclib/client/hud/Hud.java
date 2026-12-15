package com.emilio.emclib.client.hud;

import com.emilio.emclib.client.platform.ClientPlatform;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/** Drawing over the game, the same on every loader. Register from the client initializer. */
public final class Hud {
	private static final List<BooleanSupplier> HIDE_CROSSHAIR = new CopyOnWriteArrayList<>();

	private Hud() {
	}

	public enum Position {
		/** With the screen-wide effects (vignette, pumpkin, powder snow), under the hotbar and everything else. */
		OVERLAY,
		/** Above the hotbar, health and the rest of the HUD, just under the chat. */
		BEFORE_CHAT
	}

	@FunctionalInterface
	public interface Layer {
		void extract(GuiGraphicsExtractor graphics, DeltaTracker delta);
	}

	/** A layer just under the chat. */
	public static void add(Identifier id, Layer layer) {
		add(id, Position.BEFORE_CHAT, layer);
	}

	public static void add(Identifier id, Position position, Layer layer) {
		ClientPlatform.addHud(id, position, layer);
	}

	/** The crosshair is not drawn while any of these says true. */
	public static void hideCrosshair(BooleanSupplier hidden) {
		HIDE_CROSSHAIR.add(hidden);
	}

	public static boolean crosshairHidden() {
		for (BooleanSupplier hidden : HIDE_CROSSHAIR) {
			if (hidden.getAsBoolean()) {
				return true;
			}
		}
		return false;
	}
}
