package com.emilio.emclib;

import com.emilio.emclib.net.Net;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class EmcLibMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE, SettingsPayloads.Settings.CODEC)
				.toServer(SettingsPayloads.Update.TYPE, SettingsPayloads.Update.CODEC, ServerSettings::handleUpdate)
				.register();
		ServerPlayerEvents.JOIN.register(ServerSettings::sendTo);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 0) {
				ServerSettings.tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerSettings.clear());
	}
}
