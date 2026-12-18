package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Function;
import java.util.function.Supplier;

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

	public static <T extends Entity> void entityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
		EntityRendererRegistry.register(type.get(), provider);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static <T extends BlockEntity> void blockEntityRenderer(Supplier<? extends BlockEntityType<? extends T>> type, BlockEntityRendererProvider<T> provider) {
		BlockEntityRenderers.register((BlockEntityType) type.get(), (BlockEntityRendererProvider) provider);
	}

	/** Runs on the client after every resource (re)load, F3+T included. */
	public static void reloadListener(ResourceLocation id, Consumer<ResourceManager> listener) {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return id;
			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				listener.accept(manager);
			}
		});
	}

	public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void menuScreen(Supplier<? extends MenuType<? extends M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
		MenuScreens.register(type.get(), screen);
	}

	/** Fabric has no mods list of its own; the screen is reached from the EMC screen. */
	public static void configScreen(String modId, Function<Screen, Screen> screen) {
	}

	public static void renderHud(Hud.Position position, GuiGraphics graphics, float partialTick) {
		for (Hud.Layer layer : position == Hud.Position.OVERLAY ? OVERLAY : BEFORE_CHAT) {
			layer.render(graphics, partialTick);
		}
	}
}
