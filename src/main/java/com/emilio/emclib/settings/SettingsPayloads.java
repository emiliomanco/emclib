package com.emilio.emclib.settings;

import com.emilio.emclib.EmcLib;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class SettingsPayloads {
	private SettingsPayloads() {
	}

	/** One mod's server settings, and whether this player may change them. */
	public record Settings(String modId, String json, boolean canEdit) implements CustomPacketPayload {
		public static final Type<Settings> TYPE = new Type<>(EmcLib.id("settings"));
		public static final StreamCodec<ByteBuf, Settings> CODEC = StreamCodec.composite(
				ByteBufCodecs.stringUtf8(64), Settings::modId, ByteBufCodecs.stringUtf8(262144), Settings::json,
				ByteBufCodecs.BOOL, Settings::canEdit, Settings::new);

		@Override
		public Type<Settings> type() {
			return TYPE;
		}
	}

	/** An operator's changed settings, sent back to the server. */
	public record Update(String modId, String json) implements CustomPacketPayload {
		public static final Type<Update> TYPE = new Type<>(EmcLib.id("update_settings"));
		public static final StreamCodec<ByteBuf, Update> CODEC = StreamCodec.composite(
				ByteBufCodecs.stringUtf8(64), Update::modId, ByteBufCodecs.stringUtf8(262144), Update::json, Update::new);

		@Override
		public Type<Update> type() {
			return TYPE;
		}
	}
}
