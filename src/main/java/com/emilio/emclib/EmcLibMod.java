package com.emilio.emclib;

import com.emilio.emclib.event.InteractEvents;
import com.emilio.emclib.event.LivingEvents;
import com.emilio.emclib.event.PlayerEvents;
import com.emilio.emclib.event.ServerEvents;
import com.emilio.emclib.net.Net;
import com.emilio.emclib.settings.ConfigFile;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;

public class EmcLibMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE, SettingsPayloads.Settings.CODEC)
				.toServer(SettingsPayloads.Update.TYPE, SettingsPayloads.Update.CODEC, ServerSettings::handleUpdate)
				.register();
		// Play-connection JOIN runs once the client has said which packets it takes, so the settings go out right away.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerSettings.sendTo(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(ServerSettings::endTick);
		ServerLifecycleEvents.SERVER_STARTED.register(ConfigFile::serverStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ServerSettings.clear();
			ConfigFile.serverStopped(server);
		});
		hookEvents();
	}

	/** Connects EMCLib's loader-neutral events to Fabric API. */
	private static void hookEvents() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ServerEvents.STARTING.invoker().run(server));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> ServerEvents.STARTED.invoker().run(server));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> ServerEvents.STOPPING.invoker().run(server));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerEvents.STOPPED.invoker().run(server));
		ServerTickEvents.END_SERVER_TICK.register(server -> ServerEvents.END_TICK.invoker().run(server));
		ServerTickEvents.END_LEVEL_TICK.register(level -> ServerEvents.LEVEL_END_TICK.invoker().run(level));
		ServerLevelEvents.UNLOAD.register((server, level) -> ServerEvents.LEVEL_UNLOAD.invoker().run(level));
		ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> {
			for (ServerLevel level : server.getAllLevels()) {
				ServerEvents.LEVEL_SAVE.invoker().run(level);
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> ServerEvents.ENTITY_LOAD.invoker().loaded(entity, level));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> ServerEvents.REGISTER_COMMANDS.invoker().register(dispatcher));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PlayerEvents.JOIN.invoker().run(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PlayerEvents.LEAVE.invoker().run(handler.player));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> PlayerEvents.CHANGE_LEVEL.invoker().changed(player, from, to));
		EntityTrackingEvents.START_TRACKING.register((entity, player) -> PlayerEvents.START_TRACKING.invoker().started(entity, player));

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> LivingEvents.ALLOW_DAMAGE.invoker().allow(entity, source));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> LivingEvents.ALLOW_DEATH.invoker().allow(entity, source));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, taken, blocked) -> {
			if (!blocked) {
				LivingEvents.AFTER_DAMAGE.invoker().damaged(entity, source, taken);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> LivingEvents.AFTER_DEATH.invoker().died(entity, source));

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> InteractEvents.USE_BLOCK.invoker().use(player, level, hand, hit));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> InteractEvents.USE_ENTITY.invoker().use(player, level, hand, entity));
		UseItemCallback.EVENT.register((player, level, hand) -> InteractEvents.USE_ITEM.invoker().use(player, level, hand));
	}
}
