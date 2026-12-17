package com.emilio.emclib.client.settings;

import com.emilio.emclib.client.net.ClientNet;
import com.emilio.emclib.settings.ConfigFile;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/** The client end of {@code ServerSettings}: what the server sent for each mod, and whether this player may change it. */
public final class ClientSettings {
	private static final Map<String, Handle> HANDLES = new ConcurrentHashMap<>();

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

	/** The same with two lambdas: what to do with the server's settings, and how to go back to the local ones. */
	public static Handle register(String modId, BiConsumer<String, Boolean> receive, Runnable reset) {
		return register(modId, receive, reset, false);
	}

	/** The same, saying whether singleplayer edits also go through the server (settings kept in world data). */
	public static Handle register(String modId, BiConsumer<String, Boolean> receive, Runnable reset, boolean editsThroughServer) {
		return register(modId, new Target() {
			@Override
			public void receive(String json, boolean singleplayer) {
				receive.accept(json, singleplayer);
			}

			@Override
			public void reset() {
				reset.run();
			}

			@Override
			public boolean editsThroughServer() {
				return editsThroughServer;
			}
		});
	}

	/** The handle a mod registered, or null. */
	public static @Nullable Handle handle(String modId) {
		return HANDLES.get(modId);
	}

	/** Lets {@link ConfigFile#serverSettings()} files take the server's copy and send changes back. */
	public static void hookConfigFiles() {
		ConfigFile.clientSide(new ConfigFile.ClientSide() {
			@Override
			public void register(ConfigFile<?> file) {
				ClientSettings.register(file.modId(), (json, singleplayer) -> {
					// In singleplayer the server's settings are this game's own.
					if (!singleplayer) {
						file.useRemote(json);
					}
				}, file::dropRemote);
			}

			@Override
			public void commit(ConfigFile<?> file, String before) {
				if (!file.isRemote()) {
					file.save();
					// Anyone else on this game's own server (LAN) gets the new settings too.
					MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
					if (server != null) {
						file.hostChanged(server);
						ServerSettings.changed(server, file.modId());
					}
					return;
				}
				Handle handle = HANDLES.get(file.modId());
				if (handle != null) {
					handle.push(before, file.json());
				}
			}
		});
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
