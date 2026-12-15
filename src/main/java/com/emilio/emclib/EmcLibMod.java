package com.emilio.emclib;

import com.emilio.emclib.net.Net;
import com.emilio.emclib.settings.ConfigFile;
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
				.toClient(SettingsPayloads.Settings.TYPE, SettingsPayloads.Settings.CODEC)
				.toServer(SettingsPayloads.Update.TYPE, SettingsPayloads.Update.CODEC, ServerSettings::handleUpdate)
				.register();
		// Play-connection JOIN runs once the client has said which packets it takes, so the settings go out right away.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerSettings.sendTo(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(ServerSettings::endTick);
		ServerLifecycleEvents.SERVER_STARTED.register(ConfigFile::serverStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ServerSettings.clear();
			ConfigFile.serverStopped(server);
		});
	}
}
