package com.emilio.emclib.client.screen;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Extra rows for the ragdoll mod's server settings screen, one per addon, each opening the addon's own screen. */
public final class ServerSettingsRows {
	private static final List<Row> ROWS = new CopyOnWriteArrayList<>();

	private ServerSettingsRows() {
	}

	public static void add(String modId, Component label, Function<Screen, Screen> screen) {
		ROWS.removeIf(row -> row.modId().equals(modId));
		ROWS.add(new Row(modId, label, screen));
	}

	public static List<Row> all() {
		return List.copyOf(ROWS);
	}

	public record Row(String modId, Component label, Function<Screen, Screen> screen) {
	}
}
