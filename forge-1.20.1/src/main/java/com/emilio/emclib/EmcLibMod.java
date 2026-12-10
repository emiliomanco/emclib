package com.emilio.emclib;

import com.emilio.emclib.client.EmcLibClient;
import com.emilio.emclib.net.Net;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(EmcLib.MOD_ID)
public final class EmcLibMod {
	public EmcLibMod() {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE)
				.toServer(SettingsPayloads.Update.TYPE, ServerSettings::handleUpdate)
				.register();
		if (FMLEnvironment.dist.isClient()) {
			EmcLibClient.init();
		}
		IEventBus bus = MinecraftForge.EVENT_BUS;
		bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				ServerSettings.sendTo(player);
			}
		});
		bus.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 40 == 0) {
				ServerSettings.tick(event.getServer());
			}
		});
		bus.addListener((ServerStoppedEvent event) -> ServerSettings.clear());
	}
}
