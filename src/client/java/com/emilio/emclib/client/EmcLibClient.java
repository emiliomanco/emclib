package com.emilio.emclib.client;

import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.client.settings.ClientSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class EmcLibClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientNet.receive(SettingsPayloads.Settings.TYPE, ClientSettings::receive);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientSettings::reset));
		ClientSettings.hookConfigFiles();
		ClientPlatform.init();
	}
}
