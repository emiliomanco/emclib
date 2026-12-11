package com.emilio.emclib.settings;

import com.emilio.emclib.net.Net;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Settings that belong to the server. Each mod registers how to write its settings as JSON and how to take them back;
 * EMCLib sends them to every player on join, again when someone is opped or deopped, and lets operators (or the
 * singleplayer owner) send changes.
 */
public final class ServerSettings {
	private static final Map<String, Source> SOURCES = new LinkedHashMap<>();
	private static final Map<ServerPlayer, Boolean> SENT = new WeakHashMap<>();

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

	public static boolean canEdit(ServerPlayer player) {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
				|| player.level().getServer().isSingleplayerOwner(player.nameAndId());
	}

	public static void sendTo(ServerPlayer player) {
		for (String modId : SOURCES.keySet()) {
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

	public static void broadcast(MinecraftServer server, String modId) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			sendTo(player, modId);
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
		broadcast(player.level().getServer(), payload.modId());
	}

	public static void clear() {
		SENT.clear();
	}
}
