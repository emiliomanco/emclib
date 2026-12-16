package com.emilio.emclib;

import com.emilio.emclib.client.EmcLibClient;
import com.emilio.emclib.event.InteractEvents;
import com.emilio.emclib.event.LivingEvents;
import com.emilio.emclib.event.PlayerEvents;
import com.emilio.emclib.event.ServerEvents;
import com.emilio.emclib.net.Net;
import com.emilio.emclib.platform.RegPlatform;
import com.emilio.emclib.settings.ConfigFile;
import com.emilio.emclib.settings.ServerSettings;
import com.emilio.emclib.settings.SettingsPayloads;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(EmcLib.MOD_ID)
public final class EmcLibMod {
	public EmcLibMod() {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE)
				.toServer(SettingsPayloads.Update.TYPE, ServerSettings::handleUpdate)
				.register();
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		RegPlatform.init(modBus);
		if (FMLEnvironment.dist.isClient()) {
			EmcLibClient.init(modBus);
		}
		IEventBus bus = MinecraftForge.EVENT_BUS;
		bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				ServerSettings.sendTo(player);
			}
		});
		bus.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				ServerSettings.endTick(event.getServer());
			}
		});
		bus.addListener((ServerStartedEvent event) -> ConfigFile.serverStarted(event.getServer()));
		bus.addListener((ServerStoppedEvent event) -> {
			ServerSettings.clear();
			ConfigFile.serverStopped(event.getServer());
		});
		hookEvents(bus);
	}

	/** Connects EMCLib's loader-neutral events to Forge. */
	private static void hookEvents(IEventBus bus) {
		bus.addListener((ServerStartingEvent event) -> ServerEvents.STARTING.invoker().run(event.getServer()));
		bus.addListener((ServerStartedEvent event) -> ServerEvents.STARTED.invoker().run(event.getServer()));
		bus.addListener((ServerStoppingEvent event) -> ServerEvents.STOPPING.invoker().run(event.getServer()));
		bus.addListener((ServerStoppedEvent event) -> ServerEvents.STOPPED.invoker().run(event.getServer()));
		bus.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				ServerEvents.END_TICK.invoker().run(event.getServer());
			}
		});
		bus.addListener((TickEvent.LevelTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) {
				ServerEvents.LEVEL_END_TICK.invoker().run(level);
			}
		});
		bus.addListener((LevelEvent.Unload event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				ServerEvents.LEVEL_UNLOAD.invoker().run(level);
			}
		});
		bus.addListener((LevelEvent.Save event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				ServerEvents.LEVEL_SAVE.invoker().run(level);
			}
		});
		bus.addListener(EventPriority.LOWEST, false, (EntityJoinLevelEvent event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				ServerEvents.ENTITY_LOAD.invoker().loaded(event.getEntity(), level);
			}
		});
		bus.addListener((RegisterCommandsEvent event) -> ServerEvents.REGISTER_COMMANDS.invoker().register(event.getDispatcher()));

		bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				PlayerEvents.JOIN.invoker().run(player);
			}
		});
		bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				PlayerEvents.LEAVE.invoker().run(player);
			}
		});
		bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				MinecraftServer server = player.getServer();
				ServerLevel from = server.getLevel(event.getFrom());
				ServerLevel to = server.getLevel(event.getTo());
				if (from != null && to != null) {
					PlayerEvents.CHANGE_LEVEL.invoker().changed(player, from, to);
				}
			}
		});
		bus.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				PlayerEvents.START_TRACKING.invoker().started(event.getTarget(), player);
			}
		});

		bus.addListener((LivingAttackEvent event) -> {
			if (!event.getEntity().level().isClientSide() && !LivingEvents.ALLOW_DAMAGE.invoker().allow(event.getEntity(), event.getSource())) {
				event.setCanceled(true);
			}
		});
		bus.addListener((LivingDeathEvent event) -> {
			if (!event.getEntity().level().isClientSide() && !LivingEvents.ALLOW_DEATH.invoker().allow(event.getEntity(), event.getSource())) {
				event.setCanceled(true);
			}
		});
		bus.addListener(EventPriority.LOWEST, false, (LivingDeathEvent event) -> {
			if (!event.getEntity().level().isClientSide()) {
				LivingEvents.AFTER_DEATH.invoker().died(event.getEntity(), event.getSource());
			}
		});
		bus.addListener(EventPriority.LOWEST, false, (LivingDamageEvent event) -> {
			if (!event.getEntity().level().isClientSide()) {
				LivingEvents.AFTER_DAMAGE.invoker().damaged(event.getEntity(), event.getSource(), event.getAmount());
			}
		});

		bus.addListener((PlayerInteractEvent.RightClickBlock event) -> {
			InteractionResult result = InteractEvents.USE_BLOCK.invoker().use(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result != InteractionResult.PASS) {
				event.setCancellationResult(result);
				event.setCanceled(true);
			}
		});
		bus.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
			InteractionResult result = InteractEvents.USE_ENTITY.invoker().use(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
			if (result != InteractionResult.PASS) {
				event.setCancellationResult(result);
				event.setCanceled(true);
			}
		});
		bus.addListener((PlayerInteractEvent.RightClickItem event) -> {
			InteractionResult result = InteractEvents.USE_ITEM.invoker().use(event.getEntity(), event.getLevel(), event.getHand());
			if (result != InteractionResult.PASS) {
				event.setCancellationResult(result);
				event.setCanceled(true);
			}
		});
	}
}
