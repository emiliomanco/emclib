package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The client things the loader does for us. HUD layers are drawn by {@code GuiMixin}. */
public final class ClientPlatform {
	private static final List<Hud.Layer> OVERLAY = new CopyOnWriteArrayList<>();
	private static final List<Hud.Layer> BEFORE_CHAT = new CopyOnWriteArrayList<>();

	private ClientPlatform() {
	}

	public static KeyMapping registerKey(KeyMapping key) {
		return KeyBindingHelper.registerKeyBinding(key);
	}

	public static void addHud(ResourceLocation id, Hud.Position position, Hud.Layer layer) {
		(position == Hud.Position.OVERLAY ? OVERLAY : BEFORE_CHAT).add(layer);
	}

	public static void renderHud(Hud.Position position, GuiGraphics graphics, float partialTick) {
		for (Hud.Layer layer : position == Hud.Position.OVERLAY ? OVERLAY : BEFORE_CHAT) {
			layer.render(graphics, partialTick);
		}
	}
}
