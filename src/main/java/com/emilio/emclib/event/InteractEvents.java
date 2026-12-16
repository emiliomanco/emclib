package com.emilio.emclib.event;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Right clicks, the same on every loader. Fired on both sides, like the loaders' own events: check
 * {@code level.isClientSide()}. The first answer that is not PASS cancels the vanilla action and is used instead.
 */
public final class InteractEvents {
	public static final Event<UseBlock> USE_BLOCK = Event.create(listeners -> (player, level, hand, hit) -> {
		for (UseBlock listener : listeners) {
			InteractionResult result = listener.use(player, level, hand, hit);
			if (result != InteractionResult.PASS) {
				return result;
			}
		}
		return InteractionResult.PASS;
	});
	public static final Event<UseEntity> USE_ENTITY = Event.create(listeners -> (player, level, hand, entity) -> {
		for (UseEntity listener : listeners) {
			InteractionResult result = listener.use(player, level, hand, entity);
			if (result != InteractionResult.PASS) {
				return result;
			}
		}
		return InteractionResult.PASS;
	});
	public static final Event<UseItem> USE_ITEM = Event.create(listeners -> (player, level, hand) -> {
		for (UseItem listener : listeners) {
			InteractionResult result = listener.use(player, level, hand);
			if (result != InteractionResult.PASS) {
				return result;
			}
		}
		return InteractionResult.PASS;
	});

	private InteractEvents() {
	}

	@FunctionalInterface
	public interface UseBlock {
		InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit);
	}

	@FunctionalInterface
	public interface UseEntity {
		InteractionResult use(Player player, Level level, InteractionHand hand, Entity entity);
	}

	@FunctionalInterface
	public interface UseItem {
		InteractionResult use(Player player, Level level, InteractionHand hand);
	}
}
