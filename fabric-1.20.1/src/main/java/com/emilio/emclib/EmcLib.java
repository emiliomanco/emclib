package com.emilio.emclib;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared pieces for emiliomanco's mods: networking, settings, config files, keys, HUD, screens and the ragdoll bridge. */
public final class EmcLib {
	public static final String MOD_ID = "emclib";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private EmcLib() {
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
