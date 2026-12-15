package com.emilio.emclib.client;

import com.emilio.emclib.client.platform.ClientPlatform;
import net.minecraft.client.KeyMapping;

/** Key bindings, the same on every loader. */
public final class ClientKeys {
	private ClientKeys() {
	}

	/** Adds the key to the controls screen. Call from the client initializer (on Forge, while the mod is constructed). */
	public static KeyMapping register(KeyMapping key) {
		return ClientPlatform.registerKey(key);
	}
}
