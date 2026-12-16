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
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;

public class EmcLibMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE)
				.toServer(SettingsPayloads.Update.TYPE, ServerSettings::handleUpdate)
				.register();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerSettings.sendTo(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(ServerSettings::endTick);
		ServerLifecycleEvents.SERVER_STARTED.register(ConfigFile::serverStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ServerSettings.clear();
			ConfigFile.serverStopped(server);
		});
		hookEvents();
	}

	/**
	 * Connects EMCLib's loader-neutral events to Fabric API. AFTER_DAMAGE and LEVEL_SAVE have no Fabric API event on
	 * 1.20.1: mixin.LivingEntityDamageMixin (all loaders) and mixin.fabric.ServerLevelMixin fire them.
	 */
	private static void hookEvents() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ServerEvents.STARTING.invoker().run(server));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> ServerEvents.STARTED.invoker().run(server));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> ServerEvents.STOPPING.invoker().run(server));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerEvents.STOPPED.invoker().run(server));
		ServerTickEvents.END_SERVER_TICK.register(server -> ServerEvents.END_TICK.invoker().run(server));
		ServerTickEvents.END_WORLD_TICK.register(level -> ServerEvents.LEVEL_END_TICK.invoker().run(level));
		ServerWorldEvents.UNLOAD.register((server, level) -> ServerEvents.LEVEL_UNLOAD.invoker().run(level));
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> ServerEvents.ENTITY_LOAD.invoker().loaded(entity, level));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> ServerEvents.REGISTER_COMMANDS.invoker().register(dispatcher));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PlayerEvents.JOIN.invoker().run(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PlayerEvents.LEAVE.invoker().run(handler.player));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> PlayerEvents.CHANGE_LEVEL.invoker().changed(player, from, to));
		EntityTrackingEvents.START_TRACKING.register((entity, player) -> PlayerEvents.START_TRACKING.invoker().started(entity, player));

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> LivingEvents.ALLOW_DAMAGE.invoker().allow(entity, source));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> LivingEvents.ALLOW_DEATH.invoker().allow(entity, source));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> LivingEvents.AFTER_DEATH.invoker().died(entity, source));

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> InteractEvents.USE_BLOCK.invoker().use(player, level, hand, hit));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> InteractEvents.USE_ENTITY.invoker().use(player, level, hand, entity));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			InteractionResult result = InteractEvents.USE_ITEM.invoker().use(player, level, hand);
			return switch (result) {
				case PASS -> InteractionResultHolder.pass(stack);
				case FAIL -> InteractionResultHolder.fail(stack);
				case CONSUME, CONSUME_PARTIAL -> InteractionResultHolder.consume(stack);
				default -> InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
			};
		});
	}
}
