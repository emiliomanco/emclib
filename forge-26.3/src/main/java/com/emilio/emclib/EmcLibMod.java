package com.emilio.emclib;

import com.emilio.emclib.client.EmcLibClient;
import com.emilio.emclib.net.Net;
import com.emilio.emclib.settings.ConfigFile;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(EmcLib.MOD_ID)
public final class EmcLibMod {
	public EmcLibMod(FMLJavaModLoadingContext context) {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE, SettingsPayloads.Settings.CODEC)
				.toServer(SettingsPayloads.Update.TYPE, SettingsPayloads.Update.CODEC, ServerSettings::handleUpdate)
				.register();
		if (FMLEnvironment.dist.isClient()) {
			EmcLibClient.init(context);
		}
		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				ServerSettings.sendTo(player);
			}
		});
		TickEvent.ServerTickEvent.Post.BUS.addListener(event -> ServerSettings.endTick(event.server()));
		ServerStartedEvent.BUS.addListener(event -> ConfigFile.serverStarted(event.getServer()));
		ServerStoppedEvent.BUS.addListener(event -> {
			ServerSettings.clear();
			ConfigFile.serverStopped(event.getServer());
		});
	}
}
