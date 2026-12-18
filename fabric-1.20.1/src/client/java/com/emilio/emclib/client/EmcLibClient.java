package com.emilio.emclib.client;

import com.emilio.emclib.client.event.ClientEvents;
import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.client.screen.EmcButton;
import com.emilio.emclib.client.settings.ClientSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;

public class EmcLibClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientNet.receive(SettingsPayloads.Settings.TYPE, ClientSettings::receive);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientSettings::reset));
		ClientSettings.hookConfigFiles();
		com.emilio.emclib.client.model.ClientModels.init();

		// ALLOW_SCROLL has no Fabric API event on 1.20.1: client.mixin.MouseHandlerMixin fires it.
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientEvents.END_TICK.invoker().tick(client));
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> ClientEvents.JOIN.invoker().tick(client)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> ClientEvents.DISCONNECT.invoker().run()));
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> ClientEvents.ATTACK.invoker().attack(client, player));
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> EmcButton.addTo(screen, Screens.getButtons(screen)::add));
	}
}
