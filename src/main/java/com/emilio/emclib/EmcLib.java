package com.emilio.emclib;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared pieces for emiliomanco's mods: networking, server settings, settings screens and the ragdoll bridge. */
public final class EmcLib {
	public static final String MOD_ID = "emclib";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private EmcLib() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
