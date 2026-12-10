package com.emilio.emclib.client.settings;

import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** The client end of {@code ServerSettings}: what the server sent for each mod, and whether this player may change it. */
public final class ClientSettings {
	private static final Map<String, Handle> HANDLES = new HashMap<>();

	private ClientSettings() {
	}

	public interface Target {
		/** The server's settings. In singleplayer they are this game's own, so most mods ignore them then. */
		void receive(String json, boolean singleplayer);

		/** Left the server: go back to the local settings. */
		void reset();

		/**
		 * Mods whose settings are only ever applied by the server (saved data, game rules) also send changes from
		 * singleplayer; mods that edit a shared config object do not.
		 */
		default boolean editsThroughServer() {
			return false;
		}
	}

	public static Handle register(String modId, Target target) {
		Handle handle = new Handle(modId, target);
		HANDLES.put(modId, handle);
		return handle;
	}

	public static void receive(SettingsPayloads.Settings payload) {
		Handle handle = HANDLES.get(payload.modId());
		if (handle == null) {
			return;
		}
		boolean singleplayer = Minecraft.getInstance().hasSingleplayerServer();
		handle.json = payload.json();
		handle.remote = !singleplayer;
		handle.canEdit = singleplayer || payload.canEdit();
		handle.target.receive(payload.json(), singleplayer);
	}

	public static void reset() {
		for (Handle handle : HANDLES.values()) {
			boolean had = handle.json != null;
			handle.json = null;
			handle.remote = false;
			handle.canEdit = true;
			if (had) {
				handle.target.reset();
			}
		}
	}

	public static final class Handle {
		private final String modId;
		private final Target target;
		private @Nullable String json;
		private boolean remote;
		private boolean canEdit = true;

		private Handle(String modId, Target target) {
			this.modId = modId;
			this.target = target;
		}

		/** The last settings the server sent, null while not on a server with the mod. */
		public @Nullable String json() {
			return this.json;
		}

		/** On someone else's server. */
		public boolean isRemote() {
			return this.remote;
		}

		public boolean canEdit() {
			return this.canEdit;
		}

		/** Sends the settings back if they changed and this player may change them. */
		public void push(String before, String now) {
			if (this.json == null || !this.canEdit || now.equals(before) || !(this.remote || this.target.editsThroughServer())) {
				return;
			}
			ClientNet.send(new SettingsPayloads.Update(this.modId, now));
		}
	}
}
