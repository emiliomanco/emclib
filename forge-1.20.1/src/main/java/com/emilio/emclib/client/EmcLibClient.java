package com.emilio.emclib.client;

import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.client.settings.ClientSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class EmcLibClient {
	private EmcLibClient() {
	}

	public static void init(IEventBus modBus) {
		ClientNet.receive(SettingsPayloads.Settings.TYPE, ClientSettings::receive);
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> Minecraft.getInstance().execute(ClientSettings::reset));
		ClientSettings.hookConfigFiles();
		ClientPlatform.init(modBus);
	}
}
