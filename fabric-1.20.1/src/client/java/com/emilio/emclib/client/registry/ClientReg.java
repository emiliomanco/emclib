package com.emilio.emclib.client.registry;

import com.emilio.emclib.client.platform.ClientPlatform;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/** Client registrations, the same on every loader. Call from the client initializer (Forge: the mod constructor). */
public final class ClientReg {
	private ClientReg() {
	}

	public static <T extends Entity> void entityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
		ClientPlatform.entityRenderer(type, provider);
	}

	/** An entity drawn by nothing (thrown helpers, markers). */
	public static void noopRenderer(EntityType<?> type) {
		entityRenderer(type, NoopRenderer::new);
	}

	public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void menuScreen(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, S> screen) {
		ClientPlatform.menuScreen(type, screen);
	}
}
