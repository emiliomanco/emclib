package com.emilio.emclib.client.screen;

import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.platform.Loader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Function;

/**
 * A mod's settings screen. Forge shows it from the mods list; on every loader it also gets a row, with the mod's name,
 * in the EMC screen that EMCLib opens from Options. Fabric's Mod Menu is not hooked.
 */
public final class ConfigScreens {
	private ConfigScreens() {
	}

	public static void register(String modId, Function<Screen, Screen> screen) {
		ClientPlatform.configScreen(modId, screen);
		ClientRows.add(modId, Component.literal(Loader.modName(modId)), screen);
	}
}
