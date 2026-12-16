package com.emilio.emclib.platform;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** Fabric registers right away. */
public final class RegPlatform {
	private RegPlatform() {
	}

	public static <V, T extends V> void register(Registry<V> registry, ResourceLocation id, T value) {
		Registry.register(registry, id, value);
	}

	public static <T extends LivingEntity> void attributes(EntityType<T> type, Supplier<AttributeSupplier.Builder> attributes) {
		FabricDefaultAttributeRegistry.register(type, attributes.get());
	}

	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
		ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> entries.addAfter(after, List.copyOf(stacks.get())));
	}
}
