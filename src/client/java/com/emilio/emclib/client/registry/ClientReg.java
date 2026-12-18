package com.emilio.emclib.client.registry;

import com.emilio.emclib.client.platform.ClientPlatform;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** Client registrations, the same on every loader. Call from the client initializer (Forge: the mod constructor). */
public final class ClientReg {
	private ClientReg() {
	}

	public static <T extends Entity> void entityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
		ClientPlatform.entityRenderer(() -> type, provider);
	}

	/** For a type from {@code Reg.entity(id, factory)}: Forge looks it up only when it asks for renderers. */
	public static <T extends Entity> void entityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
		ClientPlatform.entityRenderer(type, provider);
	}

	/** An entity drawn by nothing (thrown helpers, markers). */
	public static void noopRenderer(EntityType<?> type) {
		noopRenderer(() -> type);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void noopRenderer(Supplier<? extends EntityType<?>> type) {
		ClientPlatform.entityRenderer((Supplier) type, (EntityRendererProvider) NoopRenderer::new);
	}

	public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void menuScreen(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, S> screen) {
		ClientPlatform.menuScreen(() -> type, screen);
	}

	public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void menuScreen(Supplier<? extends MenuType<? extends M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
		ClientPlatform.menuScreen(type, screen);
	}

	public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
		ClientPlatform.blockEntityRenderer(() -> type, provider);
	}

	/** For a type from {@code Reg}: Forge looks it up only when it asks for renderers. */
	public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(Supplier<? extends BlockEntityType<? extends T>> type, BlockEntityRendererProvider<T, S> provider) {
		ClientPlatform.blockEntityRenderer(type, provider);
	}
}
