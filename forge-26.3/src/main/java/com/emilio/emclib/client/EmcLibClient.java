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
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class EmcLibClient {
	private EmcLibClient() {
	}

	public static void init(FMLJavaModLoadingContext context) {
		ClientNet.receive(SettingsPayloads.Settings.TYPE, ClientSettings::receive);
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> Minecraft.getInstance().execute(ClientSettings::reset));
		ClientSettings.hookConfigFiles();
		com.emilio.emclib.client.model.ClientModels.init();
		ClientPlatform.init(context);

		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ClientEvents.END_TICK.invoker().tick(Minecraft.getInstance()));
		ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(event -> Minecraft.getInstance().execute(() -> ClientEvents.JOIN.invoker().tick(Minecraft.getInstance())));
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> Minecraft.getInstance().execute(() -> ClientEvents.DISCONNECT.invoker().run()));
		InputEvent.MouseScrollingEvent.BUS.addListener(event -> Minecraft.getInstance().gui.screen() == null
				&& !ClientEvents.ALLOW_SCROLL.invoker().allow(event.getDeltaX(), event.getDeltaY()));
		InputEvent.InteractionKeyMappingTriggered.Attack.BUS.addListener(event -> {
			Minecraft client = Minecraft.getInstance();
			if (client.player != null && ClientEvents.ATTACK.invoker().attack(client, client.player)) {
				event.setSwingHand(false);
				return true;
			}
			return false;
		});
		ScreenEvent.Init.Post.BUS.addListener(event -> EmcButton.addTo(event.getScreen(), event::addListener));
	}
}
