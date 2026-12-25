package com.emilio.emclib.platform;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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

	public static <V> void register(Registry<V> registry, Identifier id, Supplier<? extends V> factory) {
		Registry.register(registry, id, factory.get());
	}

	public static void attributes(Supplier<? extends EntityType<? extends LivingEntity>> type, Supplier<AttributeSupplier.Builder> attributes) {
		FabricDefaultAttributeRegistry.register(type.get(), attributes.get());
	}

	public static CreativeModeTab.Builder creativeTab() {
		return FabricCreativeModeTab.builder();
	}

	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
		CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.insertAfter(after, List.copyOf(stacks.get())));
	}
}
