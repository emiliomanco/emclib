package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Function;
import java.util.function.Supplier;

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

	public static <T extends Entity> void entityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
		EntityRendererRegistry.register(type.get(), provider);
	}

	public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void menuScreen(Supplier<? extends MenuType<? extends M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
		MenuScreens.register(type.get(), screen);
	}

	/** Fabric has no mods list of its own; the screen is reached from the EMC screen. */
	public static void configScreen(String modId, Function<Screen, Screen> screen) {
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
