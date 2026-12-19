package com.emilio.emclib.client.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** One screen for all of emiliomanco's mods: a row per mod. Addon server settings ({@link ServerSettingsRows}) are
 * not listed here: they go inside the ragdoll mod's server settings screen. */
public final class EmcScreen extends ListScreen {
	public EmcScreen(Screen lastScreen) {
		super(lastScreen, Component.translatableWithFallback("emclib.screen.title", "EMC"));
	}

	@Override
	protected void addOptions() {
		for (ClientRows.Row row : ClientRows.all()) {
			this.list.addBig(Button.builder(row.label(), button -> this.minecraft.setScreen(row.screen().apply(this))).width(310).build());
		}
	}
}
