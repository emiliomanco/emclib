package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.List;

/**
 * The client things the loader does for us. Forge asks for keys and HUD layers later, so they wait in lists. ForgeGui
 * replaces Gui.render, so the layers go through Forge's overlays and not a mixin.
 */
public final class ClientPlatform {
	private static final List<KeyMapping> KEYS = new ArrayList<>();
	private static final List<HudLayer> HUD = new ArrayList<>();

	private ClientPlatform() {
	}

	public static KeyMapping registerKey(KeyMapping key) {
		KEYS.add(key);
		return key;
	}

	public static void addHud(ResourceLocation id, Hud.Position position, Hud.Layer layer) {
		HUD.add(new HudLayer(id, position, layer));
	}

	/** Called once while EMCLib is constructed. */
	public static void init(IEventBus modBus) {
		modBus.addListener((RegisterKeyMappingsEvent event) -> KEYS.forEach(event::register));
		modBus.addListener((RegisterGuiOverlaysEvent event) -> {
			for (HudLayer hud : HUD) {
				Hud.Layer layer = hud.layer();
				String name = hud.id().getNamespace() + "_" + hud.id().getPath();
				switch (hud.position()) {
					case OVERLAY -> event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), name,
							(gui, graphics, partialTick, width, height) -> layer.render(graphics, partialTick));
					case BEFORE_CHAT -> event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(), name,
							(gui, graphics, partialTick, width, height) -> layer.render(graphics, partialTick));
				}
			}
		});
		MinecraftForge.EVENT_BUS.addListener((RenderGuiOverlayEvent.Pre event) -> {
			if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) && Hud.crosshairHidden()) {
				event.setCanceled(true);
			}
		});
	}

	private record HudLayer(ResourceLocation id, Hud.Position position, Hud.Layer layer) {
	}
}
