package com.emilio.emclib.client.screen;

import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.platform.Loader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * A mod's settings screen in the loader's mods list: Forge's "Config" button, and on Fabric Mod Menu when it is
 * installed (EMCLib's "modmenu" entrypoint, no dependency for the mod).
 */
public final class ConfigScreens {
	private static final Map<String, Function<Screen, Screen>> SCREENS = new ConcurrentHashMap<>();

	private ConfigScreens() {
	}

	/** In the mods list and as a row, with the mod's name, in the EMC screen that EMCLib opens from Options. */
	public static void register(String modId, Function<Screen, Screen> screen) {
		modsList(modId, screen);
		ClientRows.add(modId, Component.literal(Loader.modName(modId)), screen);
	}

	/** Only in the mods list: for a screen that already has its row elsewhere (e.g. {@link ServerSettingsRows}). */
	public static void modsList(String modId, Function<Screen, Screen> screen) {
		SCREENS.put(modId, screen);
		ClientPlatform.configScreen(modId, screen);
	}

	/** Every screen registered for the mods list, by mod id. */
	public static Map<String, Function<Screen, Screen>> all() {
		return Map.copyOf(SCREENS);
	}
}
