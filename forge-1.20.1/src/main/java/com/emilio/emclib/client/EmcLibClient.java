package com.emilio.emclib.client;

import com.emilio.emclib.client.event.ClientEvents;
import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.client.screen.EmcButton;
import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.client.settings.ClientSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class EmcLibClient {
	private EmcLibClient() {
	}

	public static void init(IEventBus modBus) {
		ClientNet.receive(SettingsPayloads.Settings.TYPE, ClientSettings::receive);
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> Minecraft.getInstance().execute(ClientSettings::reset));
		ClientSettings.hookConfigFiles();
		com.emilio.emclib.client.model.ClientModels.init();
		ClientPlatform.init(modBus);

		IEventBus bus = MinecraftForge.EVENT_BUS;
		bus.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				ClientEvents.END_TICK.invoker().tick(Minecraft.getInstance());
			}
		});
		bus.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> Minecraft.getInstance().execute(() -> ClientEvents.JOIN.invoker().tick(Minecraft.getInstance())));
		bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> Minecraft.getInstance().execute(() -> ClientEvents.DISCONNECT.invoker().run()));
		bus.addListener((InputEvent.MouseScrollingEvent event) -> {
			if (Minecraft.getInstance().screen == null && !ClientEvents.ALLOW_SCROLL.invoker().allow(0.0, event.getScrollDelta())) {
				event.setCanceled(true);
			}
		});
		bus.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
			Minecraft client = Minecraft.getInstance();
			if (event.isAttack() && client.player != null && ClientEvents.ATTACK.invoker().attack(client, client.player)) {
				event.setSwingHand(false);
				event.setCanceled(true);
			}
		});
		bus.addListener((ScreenEvent.Init.Post event) -> EmcButton.addTo(event.getScreen(), event::addListener));
	}
}
