package com.emilio.emclib.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Server lifecycle hooks, the same on every loader. EMCLib connects them to Fabric API or Forge; mods register in
 * their initializer (Forge: their constructor). Only the logical server fires them.
 */
public final class ServerEvents {
	/** Before the worlds load. */
	public static final Event<ServerCallback> STARTING = Events.server();
	/** Worlds loaded, about to tick. */
	public static final Event<ServerCallback> STARTED = Events.server();
	/** About to stop; the worlds are still there (save here). */
	public static final Event<ServerCallback> STOPPING = Events.server();
	/** Stopped; clear what was kept for this server. */
	public static final Event<ServerCallback> STOPPED = Events.server();
	/** End of every server tick. */
	public static final Event<ServerCallback> END_TICK = Events.server();
	/** End of every tick of each loaded level. */
	public static final Event<LevelCallback> LEVEL_END_TICK = Events.level();
	/** A level is being unloaded. */
	public static final Event<LevelCallback> LEVEL_UNLOAD = Events.level();
	/** A level is being saved (autosave, /save-all, stopping). */
	public static final Event<LevelCallback> LEVEL_SAVE = Events.level();
	/** An entity was added to a server level (loaded from disk or spawned). */
	public static final Event<EntityLoad> ENTITY_LOAD = Event.create(listeners -> (entity, level) -> {
		for (EntityLoad listener : listeners) {
			listener.loaded(entity, level);
		}
	});
	/** Register commands. Fired again whenever the server rebuilds its commands. */
	public static final Event<Commands> REGISTER_COMMANDS = Event.create(listeners -> dispatcher -> {
		for (Commands listener : listeners) {
			listener.register(dispatcher);
		}
	});

	private ServerEvents() {
	}

	@FunctionalInterface
	public interface ServerCallback {
		void run(MinecraftServer server);
	}

	@FunctionalInterface
	public interface LevelCallback {
		void run(ServerLevel level);
	}

	@FunctionalInterface
	public interface EntityLoad {
		void loaded(Entity entity, ServerLevel level);
	}

	@FunctionalInterface
	public interface Commands {
		void register(CommandDispatcher<CommandSourceStack> dispatcher);
	}
}
