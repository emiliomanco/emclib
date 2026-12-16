package com.emilio.emclib.settings;

import com.emilio.emclib.net.Net;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * Settings that belong to the server. Each mod registers how to write its settings as JSON and how to take them back;
 * EMCLib sends them to every player on join, again when someone is opped or deopped, and lets operators (or the
 * singleplayer owner) send changes.
 */
public final class ServerSettings {
	private static final Map<String, Source> SOURCES = Collections.synchronizedMap(new LinkedHashMap<>());
	private static final Map<ServerPlayer, Boolean> SENT = Collections.synchronizedMap(new WeakHashMap<>());
	/** Mods whose settings changed this tick; each is sent once when the tick ends. */
	private static final Set<String> CHANGED = ConcurrentHashMap.newKeySet();

	private ServerSettings() {
	}

	public interface Source {
		/** The settings as they are on this server. */
		String json(MinecraftServer server);

		/** Takes settings an operator sent; false if they were refused, and the operator gets the current ones back. */
		boolean apply(ServerPlayer editor, String json);
	}

	public static void register(String modId, Source source) {
		SOURCES.put(modId, source);
	}

	/** The same with two lambdas: how to write the settings, and how to take an operator's changes. */
	public static void register(String modId, Function<MinecraftServer, String> json, BiPredicate<ServerPlayer, String> apply) {
		register(modId, new Source() {
			@Override
			public String json(MinecraftServer server) {
				return json.apply(server);
			}

			@Override
			public boolean apply(ServerPlayer editor, String text) {
				return apply.test(editor, text);
			}
		});
	}

	private static List<String> sourceIds() {
		synchronized (SOURCES) {
			return List.copyOf(SOURCES.keySet());
		}
	}

	public static boolean canEdit(ServerPlayer player) {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
				|| player.level().getServer().isSingleplayerOwner(player.nameAndId());
	}

	public static void sendTo(ServerPlayer player) {
		for (String modId : sourceIds()) {
			sendTo(player, modId);
		}
	}

	public static void sendTo(ServerPlayer player, String modId) {
		Source source = SOURCES.get(modId);
		if (source == null || !Net.canSend(player, SettingsPayloads.Settings.TYPE)) {
			return;
		}
		boolean canEdit = canEdit(player);
		SENT.put(player, canEdit);
		Net.send(player, new SettingsPayloads.Settings(modId, source.json(player.level().getServer()), canEdit));
	}

	/**
	 * Marks the mod's settings as changed; everyone gets them once, when this server tick ends. Use it instead of
	 * {@link #broadcast} when one change sets several values. Safe from any thread.
	 */
	public static void changed(MinecraftServer server, String modId) {
		CHANGED.add(modId);
	}

	/** Sends the mod's settings to everyone right now. */
	public static void broadcast(MinecraftServer server, String modId) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			sendTo(player, modId);
		}
	}

	/** Called by EMCLib at the end of every server tick. */
	public static void endTick(MinecraftServer server) {
		if (!CHANGED.isEmpty()) {
			List<String> changed = new ArrayList<>(CHANGED);
			CHANGED.removeAll(changed);
			for (String modId : changed) {
				broadcast(server, modId);
			}
		}
		if (server.getTickCount() % 40 == 0) {
			ConfigFile.tick(server);
			tick(server);
		}
	}

	/** Re-sends to anyone who was opped or deopped since. Called every couple of seconds. */
	public static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Boolean sent = SENT.get(player);
			if (sent == null || sent != canEdit(player)) {
				sendTo(player);
			}
		}
	}

	public static void handleUpdate(ServerPlayer player, SettingsPayloads.Update payload) {
		Source source = SOURCES.get(payload.modId());
		if (source == null) {
			return;
		}
		if (!canEdit(player) || !source.apply(player, payload.json())) {
			sendTo(player, payload.modId());
			return;
		}
		changed(player.level().getServer(), payload.modId());
	}

	public static void clear() {
		SENT.clear();
		CHANGED.clear();
	}
}
