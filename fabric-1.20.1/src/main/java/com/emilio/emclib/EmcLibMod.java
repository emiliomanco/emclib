package com.emilio.emclib;

import com.emilio.emclib.net.Net;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class EmcLibMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE)
				.toServer(SettingsPayloads.Update.TYPE, ServerSettings::handleUpdate)
				.register();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerSettings.sendTo(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 0) {
				ServerSettings.tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerSettings.clear());
	}
}
