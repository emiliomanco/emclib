package com.emilio.emclib.platform;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** What the mod loader knows: the config folder and the other mods. The same calls on every loader. */
public final class Loader {
	private Loader() {
	}

	/** The game's config folder. */
	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	public static boolean isLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	/** The name a mod goes by, or its id when it is not installed. */
	public static String modName(String modId) {
		return FabricLoader.getInstance().getModContainer(modId).map(mod -> mod.getMetadata().getName()).orElse(modId);
	}
}
