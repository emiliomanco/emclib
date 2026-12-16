package com.emilio.emclib.registry;

import com.emilio.emclib.platform.RegPlatform;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Arrays;
import java.util.Collection;
import java.util.function.Supplier;

/**
 * Registering game objects the same way on every loader. Call it from the mod's initializer (Forge: its constructor).
 * Fabric registers right away; Forge keeps the entries and registers them when it fires RegisterEvent.
 */
public final class Reg {
	private Reg() {
	}

	/** Any registry, e.g. {@code Reg.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, type)}. */
	public static <V, T extends V> T register(Registry<V> registry, ResourceLocation id, T value) {
		RegPlatform.register(registry, id, value);
		return value;
	}

	public static <T extends Item> T item(ResourceLocation id, T item) {
		return register(BuiltInRegistries.ITEM, id, item);
	}

	public static <T extends Entity> EntityType<T> entity(ResourceLocation id, EntityType<T> type) {
		return register(BuiltInRegistries.ENTITY_TYPE, id, type);
	}

	/** A living entity with its default attributes (Fabric: FabricDefaultAttributeRegistry, Forge: EntityAttributeCreationEvent). */
	public static <T extends LivingEntity> EntityType<T> entity(ResourceLocation id, EntityType<T> type, Supplier<AttributeSupplier.Builder> attributes) {
		entity(id, type);
		RegPlatform.attributes(type, attributes);
		return type;
	}

	public static <T extends MenuType<?>> T menu(ResourceLocation id, T type) {
		return register(BuiltInRegistries.MENU, id, type);
	}

	/** Puts the items in the creative tab right after {@code after}, in this order. */
	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, ItemLike... items) {
		creativeAfter(tab, after, () -> Arrays.stream(items).map(ItemStack::new).toList());
	}

	/** The same with stacks, asked for only when the tab is built. */
	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
		RegPlatform.creativeAfter(tab, after, stacks);
	}
}
