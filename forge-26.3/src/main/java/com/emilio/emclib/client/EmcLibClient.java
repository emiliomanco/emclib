package com.emilio.emclib.client;

import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.client.settings.ClientSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class EmcLibClient {
	private EmcLibClient() {
	}

	public static void init(FMLJavaModLoadingContext context) {
		ClientNet.receive(SettingsPayloads.Settings.TYPE, ClientSettings::receive);
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> Minecraft.getInstance().execute(ClientSettings::reset));
		ClientSettings.hookConfigFiles();
		ClientPlatform.init();
	}
}
