package com.emilio.emclib.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

/**
 * A block from {@link Reg#block} together with its BlockItem. Usable as an ItemLike (the block item, only after it is
 * registered), so it goes straight into {@link Reg#creativeAfter}.
 */
public final class BlockEntry<B extends Block> extends RegEntry<B> implements ItemLike {
	private ItemEntry<BlockItem> item;

	BlockEntry(Supplier<? extends B> factory) {
		super(factory);
	}

	void item(ItemEntry<BlockItem> item) {
		this.item = item;
	}

	/** The block's item. */
	public ItemEntry<BlockItem> item() {
		return this.item;
	}

	@Override
	public Item asItem() {
		return this.item.get();
	}
}
