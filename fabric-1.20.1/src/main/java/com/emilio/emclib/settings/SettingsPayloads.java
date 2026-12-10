package com.emilio.emclib.settings;

import com.emilio.emclib.EmcLib;
import com.emilio.emclib.net.Payload;
import net.minecraft.network.FriendlyByteBuf;

public final class SettingsPayloads {
	private SettingsPayloads() {
	}

	/** One mod's server settings, and whether this player may change them. */
	public record Settings(String modId, String json, boolean canEdit) implements Payload {
		public static final Type<Settings> TYPE = new Type<>(EmcLib.id("settings"), Settings.class,
				buf -> new Settings(buf.readUtf(64), buf.readUtf(262144), buf.readBoolean()));

		@Override
		public Type<Settings> type() {
			return TYPE;
		}

		@Override
		public void write(FriendlyByteBuf buf) {
			buf.writeUtf(this.modId, 64);
			buf.writeUtf(this.json, 262144);
			buf.writeBoolean(this.canEdit);
		}
	}

	/** An operator's changed settings, sent back to the server. */
	public record Update(String modId, String json) implements Payload {
		public static final Type<Update> TYPE = new Type<>(EmcLib.id("update_settings"), Update.class,
				buf -> new Update(buf.readUtf(64), buf.readUtf(262144)));

		@Override
		public Type<Update> type() {
			return TYPE;
		}

		@Override
		public void write(FriendlyByteBuf buf) {
			buf.writeUtf(this.modId, 64);
			buf.writeUtf(this.json, 262144);
		}
	}
}
