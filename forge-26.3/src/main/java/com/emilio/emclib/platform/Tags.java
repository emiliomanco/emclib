package com.emilio.emclib.platform;

import net.minecraft.world.level.block.state.BlockState;

/** Block groups each loader names differently. */
public final class Tags {
	private Tags() {
	}

	/** Glass blocks and glass panes, including other mods' glass that uses the loader's common tags. */
	public static boolean isGlass(BlockState state) {
		return state.is(net.minecraftforge.common.Tags.Blocks.GLASS_BLOCKS) || state.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES);
	}
}
