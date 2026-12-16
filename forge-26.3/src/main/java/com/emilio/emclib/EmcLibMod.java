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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(EmcLib.MOD_ID)
public final class EmcLibMod {
	public EmcLibMod(FMLJavaModLoadingContext context) {
		Net.channel(EmcLib.MOD_ID)
				.toClient(SettingsPayloads.Settings.TYPE, SettingsPayloads.Settings.CODEC)
				.toServer(SettingsPayloads.Update.TYPE, SettingsPayloads.Update.CODEC, ServerSettings::handleUpdate)
				.register();
		RegPlatform.init(context);
		if (FMLEnvironment.dist.isClient()) {
			EmcLibClient.init(context);
		}
		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				ServerSettings.sendTo(player);
			}
		});
		TickEvent.ServerTickEvent.Post.BUS.addListener(event -> ServerSettings.endTick(event.server()));
		ServerStartedEvent.BUS.addListener(event -> ConfigFile.serverStarted(event.getServer()));
		ServerStoppedEvent.BUS.addListener(event -> {
			ServerSettings.clear();
			ConfigFile.serverStopped(event.getServer());
		});
		hookEvents();
	}

	/** Connects EMCLib's loader-neutral events to Forge. */
	private static void hookEvents() {
		ServerStartingEvent.BUS.addListener(event -> ServerEvents.STARTING.invoker().run(event.getServer()));
		ServerStartedEvent.BUS.addListener(event -> ServerEvents.STARTED.invoker().run(event.getServer()));
		ServerStoppingEvent.BUS.addListener(event -> ServerEvents.STOPPING.invoker().run(event.getServer()));
		ServerStoppedEvent.BUS.addListener(event -> ServerEvents.STOPPED.invoker().run(event.getServer()));
		TickEvent.ServerTickEvent.Post.BUS.addListener(event -> ServerEvents.END_TICK.invoker().run(event.server()));
		TickEvent.LevelTickEvent.Post.BUS.addListener(event -> {
			if (event.level() instanceof ServerLevel level) {
				ServerEvents.LEVEL_END_TICK.invoker().run(level);
			}
		});
		LevelEvent.Unload.BUS.addListener(event -> {
			if (event.getLevel() instanceof ServerLevel level) {
				ServerEvents.LEVEL_UNLOAD.invoker().run(level);
			}
		});
		LevelEvent.Save.BUS.addListener(event -> {
			if (event.getLevel() instanceof ServerLevel level) {
				ServerEvents.LEVEL_SAVE.invoker().run(level);
			}
		});
		EntityJoinLevelEvent.BUS.addListener((event, cancelled) -> {
			if (!cancelled && event.getLevel() instanceof ServerLevel level) {
				ServerEvents.ENTITY_LOAD.invoker().loaded(event.getEntity(), level);
			}
		});
		RegisterCommandsEvent.BUS.addListener(event -> ServerEvents.REGISTER_COMMANDS.invoker().register(event.getDispatcher()));

		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				PlayerEvents.JOIN.invoker().run(player);
			}
		});
		PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				PlayerEvents.LEAVE.invoker().run(player);
			}
		});
		PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				MinecraftServer server = player.level().getServer();
				ServerLevel from = server.getLevel(event.getFrom());
				ServerLevel to = server.getLevel(event.getTo());
				if (from != null && to != null) {
					PlayerEvents.CHANGE_LEVEL.invoker().changed(player, from, to);
				}
			}
		});
		PlayerEvent.StartTracking.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				PlayerEvents.START_TRACKING.invoker().started(event.getTarget(), player);
			}
		});

		LivingAttackEvent.BUS.addListener(event -> !event.getEntity().level().isClientSide()
				&& !LivingEvents.ALLOW_DAMAGE.invoker().allow(event.getEntity(), event.getSource()));
		LivingDeathEvent.BUS.addListener(event -> !event.getEntity().level().isClientSide()
				&& !LivingEvents.ALLOW_DEATH.invoker().allow(event.getEntity(), event.getSource()));
		LivingDeathEvent.BUS.addListener((event, cancelled) -> {
			if (!cancelled && !event.getEntity().level().isClientSide()) {
				LivingEvents.AFTER_DEATH.invoker().died(event.getEntity(), event.getSource());
			}
		});
		LivingDamageEvent.BUS.addListener((event, cancelled) -> {
			if (!cancelled && !event.getEntity().level().isClientSide()) {
				LivingEvents.AFTER_DAMAGE.invoker().damaged(event.getEntity(), event.getSource(), event.getAmount());
			}
		});

		PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
			InteractionResult result = InteractEvents.USE_BLOCK.invoker().use(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result == InteractionResult.PASS) {
				return false;
			}
			event.setCancellationResult(result);
			return true;
		});
		PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(event -> {
			InteractionResult result = InteractEvents.USE_ENTITY.invoker().use(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
			if (result == InteractionResult.PASS) {
				return false;
			}
			event.setCancellationResult(result);
			return true;
		});
		PlayerInteractEvent.RightClickItem.BUS.addListener(event -> {
			InteractionResult result = InteractEvents.USE_ITEM.invoker().use(event.getEntity(), event.getLevel(), event.getHand());
			if (result == InteractionResult.PASS) {
				return false;
			}
			event.setCancellationResult(result);
			return true;
		});
	}
}