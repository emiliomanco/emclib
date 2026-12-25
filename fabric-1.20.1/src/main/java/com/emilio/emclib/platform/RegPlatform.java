package com.emilio.emclib.platform;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** Fabric registers right away. */
public final class RegPlatform {
	private RegPlatform() {
	}

	public static <V> void register(Registry<V> registry, ResourceLocation id, Supplier<? extends V> factory) {
		Registry.register(registry, id, factory.get());
	}

	public static void attributes(Supplier<? extends EntityType<? extends LivingEntity>> type, Supplier<AttributeSupplier.Builder> attributes) {
		FabricDefaultAttributeRegistry.register(type.get(), attributes.get());
	}

	public static GameRules.Key<GameRules.BooleanValue> booleanRule(String name, GameRules.Category category, boolean value) {
		return GameRuleRegistry.register(name, category, GameRuleFactory.createBooleanRule(value));
	}

	public static GameRules.Key<GameRules.IntegerValue> intRule(String name, GameRules.Category category, int value) {
		return GameRuleRegistry.register(name, category, GameRuleFactory.createIntRule(value));
	}

	public static CreativeModeTab.Builder creativeTab() {
		return FabricItemGroup.builder();
	}

	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
		ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> entries.addAfter(after, List.copyOf(stacks.get())));
	}
}
