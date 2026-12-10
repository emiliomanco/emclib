package com.emilio.emclib.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** One packet: knows its type and how to write itself. */
public interface Payload {
	Type<? extends Payload> type();

	void write(FriendlyByteBuf buf);

	record Type<T extends Payload>(ResourceLocation id, Class<T> type, Function<FriendlyByteBuf, T> reader) {
	}
}
