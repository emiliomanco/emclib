package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;

import java.util.ArrayList;
import java.util.List;

/** The client things the loader does for us. Forge asks for keys and HUD layers later, so they wait in lists. */
public final class ClientPlatform {
	private static final List<KeyMapping> KEYS = new ArrayList<>();
	private static final List<HudLayer> HUD = new ArrayList<>();

	private ClientPlatform() {
	}

	public static KeyMapping registerKey(KeyMapping key) {
		KEYS.add(key);
		return key;
	}

	public static void addHud(Identifier id, Hud.Position position, Hud.Layer layer) {
		HUD.add(new HudLayer(id, position, layer));
	}

	/** Called once while EMCLib is constructed. */
	public static void init() {
		RegisterKeyMappingsEvent.BUS.addListener(event -> KEYS.forEach(event::register));
		AddGuiOverlayLayersEvent.BUS.addListener(event -> {
			ForgeLayeredDraw draw = event.getLayeredDraw();
			draw.addConditionTo(ForgeLayeredDraw.PRE_SLEEP_STACK, ForgeLayeredDraw.CROSSHAIR, () -> !Hud.crosshairHidden());
			for (HudLayer hud : HUD) {
				Hud.Layer layer = hud.layer();
				switch (hud.position()) {
					case OVERLAY -> draw.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, hud.id(), ForgeLayeredDraw.CAMERA_OVERLAY, layer::extract);
					case BEFORE_CHAT -> draw.addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, hud.id(), ForgeLayeredDraw.CHAT_OVERLAY, layer::extract);
				}
			}
		});
	}

	private record HudLayer(Identifier id, Hud.Position position, Hud.Layer layer) {
	}
}
