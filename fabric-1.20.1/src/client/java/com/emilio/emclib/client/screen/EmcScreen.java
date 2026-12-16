package com.emilio.emclib.client.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** One screen for all of emiliomanco's mods: a row per mod, then the server settings rows. */
public final class EmcScreen extends ListScreen {
	public EmcScreen(Screen lastScreen) {
		super(lastScreen, Component.translatableWithFallback("emclib.screen.title", "EMC"));
	}

	@Override
	protected void addOptions() {
		for (ClientRows.Row row : ClientRows.all()) {
			this.list.addBig(Button.builder(row.label(), button -> this.minecraft.setScreen(row.screen().apply(this))).width(310).build());
		}
		List<ServerSettingsRows.Row> server = ServerSettingsRows.all();
		if (!server.isEmpty()) {
			this.list.addHeader(Component.translatableWithFallback("emclib.screen.server", "Server settings").withStyle(ChatFormatting.YELLOW));
			for (ServerSettingsRows.Row row : server) {
				this.list.addBig(Button.builder(row.label(), button -> this.minecraft.setScreen(row.screen().apply(this))).width(310).build());
			}
		}
	}
}
