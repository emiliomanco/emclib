package com.emilio.emclib.registry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** An item from {@link Reg#item(net.minecraft.resources.ResourceLocation, Supplier)}; usable as an ItemLike (only after it is registered). */
public final class ItemEntry<T extends Item> extends RegEntry<T> implements ItemLike {
	ItemEntry(Supplier<? extends T> factory) {
		super(factory);
	}

	@Override
	public Item asItem() {
		return get();
	}
}
