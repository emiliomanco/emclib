package com.emilio.emclib.soccer;

import com.emilio.emclib.platform.Loader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * Simple Soccer as seen by mods that only work with it when it is there. Speaks plain game types, so callers need no
 * dependency on it; without it nobody slides or dives. The answers hold on the server and on the client.
 */
public final class Soccer {
	public static final String MOD_ID = "simplesoccer";
	private static volatile @Nullable Bridge bridge;

	private Soccer() {
	}

	/** Called by Simple Soccer while it loads. Versions that do not call it are asked by the names of their classes. */
	public static void provide(Bridge implementation) {
		bridge = implementation;
	}

	/** Whether Simple Soccer is installed. */
	public static boolean present() {
		return Loader.isLoaded(MOD_ID);
	}

	/** In the middle of a slide tackle. */
	public static boolean isSliding(Entity entity) {
		return bridge().isSliding(entity);
	}

	/** In the middle of a goalkeeper's dive, from the jump until landing. */
	public static boolean isGoalieJumping(Entity entity) {
		return bridge().isGoalieJumping(entity);
	}

	/** The keeper gloves worn in Simple Soccer's own slot, or an empty stack. */
	public static ItemStack gloves(Entity entity) {
		return bridge().gloves(entity);
	}

	private static Bridge bridge() {
		Bridge current = bridge;
		return current != null ? current : ByName.INSTANCE;
	}

	public interface Bridge {
		boolean isSliding(Entity entity);

		boolean isGoalieJumping(Entity entity);

		ItemStack gloves(Entity entity);
	}

	/** Simple Soccer versions that never call {@link #provide}. Whatever a version does not have answers no. */
	private static final class ByName implements Bridge {
		static final Bridge INSTANCE = new ByName();

		private final @Nullable Method sliding = find("api.SoccerState", "isSliding", Entity.class);
		private final @Nullable Method jumping = find("api.SoccerState", "isGoalieJumping", Entity.class);
		private final @Nullable Method gloves = find("gloves.GlovesSlot", "getGloves", Entity.class);
		private final @Nullable Method isGloves = find("gloves.GlovesSlot", "isGloves", ItemStack.class);

		private static @Nullable Method find(String type, String name, Class<?> argument) {
			if (!present()) {
				return null;
			}
			try {
				return Class.forName("net.mcreator.simplesoccer." + type).getMethod(name, argument);
			} catch (ReflectiveOperationException | LinkageError e) {
				return null;
			}
		}

		private static @Nullable Object ask(@Nullable Method method, Object argument) {
			if (method == null) {
				return null;
			}
			try {
				return method.invoke(null, argument);
			} catch (ReflectiveOperationException | RuntimeException e) {
				return null;
			}
		}

		@Override
		public boolean isSliding(Entity entity) {
			return Boolean.TRUE.equals(ask(sliding, entity));
		}

		@Override
		public boolean isGoalieJumping(Entity entity) {
			return Boolean.TRUE.equals(ask(jumping, entity));
		}

		@Override
		public ItemStack gloves(Entity entity) {
			return ask(gloves, entity) instanceof ItemStack stack && Boolean.TRUE.equals(ask(isGloves, stack)) ? stack : ItemStack.EMPTY;
		}
	}
}
