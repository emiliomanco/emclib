package com.emilio.emclib.client.modmenu;

import com.emilio.emclib.client.screen.ConfigScreens;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import java.util.HashMap;
import java.util.Map;

/** Mod Menu entrypoint (Fabric, only loaded when Mod Menu is installed): every screen from ConfigScreens. */
public final class EmcModMenu implements ModMenuApi {
	@Override
	public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
		Map<String, ConfigScreenFactory<?>> factories = new HashMap<>();
		ConfigScreens.all().forEach((modId, screen) -> factories.put(modId, screen::apply));
		return factories;
	}
}
