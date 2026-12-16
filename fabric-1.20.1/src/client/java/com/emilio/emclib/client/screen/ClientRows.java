package com.emilio.emclib.client.screen;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Rows of the EMC screen, which EMCLib opens from one "EMC" button in Options. One per mod (a new add replaces it),
 * each opening the mod's own screen. Server settings rows ({@link ServerSettingsRows}) are listed there too.
 */
public final class ClientRows {
	private static final List<Row> ROWS = new CopyOnWriteArrayList<>();

	private ClientRows() {
	}

	public static void add(String modId, Component label, Function<Screen, Screen> screen) {
		ROWS.removeIf(row -> row.modId().equals(modId));
		ROWS.add(new Row(modId, label, screen));
	}

	public static List<Row> all() {
		return List.copyOf(ROWS);
	}

	public static boolean any() {
		return !ROWS.isEmpty() || !ServerSettingsRows.all().isEmpty();
	}

	public record Row(String modId, Component label, Function<Screen, Screen> screen) {
	}
}
