package com.emilio.emclib.platform;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/** What the mod loader knows: the config folder and the other mods. The same calls on every loader. */
public final class Loader {
	private Loader() {
	}

	/** The game's config folder. */
	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static boolean isLoaded(String modId) {
		return ModList.getModContainerById(modId).isPresent();
	}

	/** The name a mod goes by, or its id when it is not installed. */
	public static String modName(String modId) {
		return ModList.getModContainerById(modId).map(mod -> mod.getModInfo().getDisplayName()).orElse(modId);
	}
}
