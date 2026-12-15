package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** The client things the loader does for us. */
public final class ClientPlatform {
	private ClientPlatform() {
	}

	public static KeyMapping registerKey(KeyMapping key) {
		return KeyMappingHelper.registerKeyMapping(key);
	}

	public static void addHud(Identifier id, Hud.Position position, Hud.Layer layer) {
		switch (position) {
			case OVERLAY -> HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, id, layer::extract);
			case BEFORE_CHAT -> HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, layer::extract);
		}
	}

	/** Called once from the client initializer. */
	public static void init() {
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, crosshair -> (graphics, delta) -> {
			if (!Hud.crosshairHidden()) {
				crosshair.extractRenderState(graphics, delta);
			}
		});
	}
}
