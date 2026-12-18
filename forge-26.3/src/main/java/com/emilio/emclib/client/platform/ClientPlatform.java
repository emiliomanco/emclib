package com.emilio.emclib.client.platform;

import com.emilio.emclib.client.hud.Hud;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.concurrent.CopyOnWriteArrayList;

/** The client things the loader does for us. Forge asks for keys and HUD layers later, so they wait in lists. */
public final class ClientPlatform {
	private static final List<KeyMapping> KEYS = new CopyOnWriteArrayList<>();
	private static final List<HudLayer> HUD = new CopyOnWriteArrayList<>();
	private static final List<Renderer<?>> RENDERERS = new CopyOnWriteArrayList<>();
	private static final List<Runnable> MENU_SCREENS = new CopyOnWriteArrayList<>();
	private static final List<BlockRenderer<?, ?>> BLOCK_RENDERERS = new CopyOnWriteArrayList<>();
	private static final List<ResourceManagerReloadListener> RELOAD = new CopyOnWriteArrayList<>();

	private ClientPlatform() {
	}

	public static KeyMapping registerKey(KeyMapping key) {
		KEYS.add(key);
		return key;
	}

	public static void addHud(Identifier id, Hud.Position position, Hud.Layer layer) {
		HUD.add(new HudLayer(id, position, layer));
	}

	public static <T extends Entity> void entityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
		RENDERERS.add(new Renderer<>(type, provider));
	}

	public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(Supplier<? extends BlockEntityType<? extends T>> type, BlockEntityRendererProvider<T, S> provider) {
		BLOCK_RENDERERS.add(new BlockRenderer<>(type, provider));
	}

	/** Runs on the client after every resource (re)load, F3+T included. */
	public static void reloadListener(Identifier id, Consumer<ResourceManager> listener) {
		RELOAD.add(listener::accept);
	}

	public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void menuScreen(Supplier<? extends MenuType<? extends M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
		MENU_SCREENS.add(() -> MenuScreens.register(type.get(), screen));
	}

	/** Shown from Forge's mods list. */
	public static void configScreen(String modId, Function<Screen, Screen> screen) {
		ModList.getModContainerById(modId).ifPresent(container -> container.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory(parent -> screen.apply(parent))));
	}

	/** Called once while EMCLib is constructed. */
	public static void init(FMLJavaModLoadingContext context) {
		EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> {
			for (Renderer<?> renderer : RENDERERS) {
				renderer.register(event);
			}
			for (BlockRenderer<?, ?> renderer : BLOCK_RENDERERS) {
				renderer.register(event);
			}
		});
		RegisterClientReloadListenersEvent.BUS.addListener(event -> RELOAD.forEach(event::registerReloadListener));
		FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event -> event.enqueueWork(() -> MENU_SCREENS.forEach(Runnable::run)));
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

	private record Renderer<T extends Entity>(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
		void register(EntityRenderersEvent.RegisterRenderers event) {
			event.registerEntityRenderer(this.type.get(), this.provider);
		}
	}

	private record BlockRenderer<T extends BlockEntity, S extends BlockEntityRenderState>(Supplier<? extends BlockEntityType<? extends T>> type, BlockEntityRendererProvider<T, S> provider) {
		void register(EntityRenderersEvent.RegisterRenderers event) {
			event.registerBlockEntityRenderer(this.type.get(), this.provider);
		}
	}

	private record HudLayer(Identifier id, Hud.Position position, Hud.Layer layer) {
	}
}
