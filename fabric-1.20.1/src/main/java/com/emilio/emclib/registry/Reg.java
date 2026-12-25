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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.Arrays;
import java.util.Collection;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Registering game objects the same way on every loader. Call it from the mod's initializer (Forge: its constructor).
 * Fabric registers right away; Forge keeps the entries and registers them when it fires RegisterEvent.
 * <p>
 * Forge refuses new items, entity types and the like outside its register event, so on Forge pass a factory
 * ({@code Reg.item(id, () -> new MyItem(...))}) and keep the returned {@link RegEntry}. Items and menus only take
 * factories; {@link #register} and {@link #entity(ResourceLocation, EntityType)} with an instance are only safe for objects that
 * can be built early (they are fine on Fabric).
 */
public final class Reg {
	private Reg() {
	}

	/** Any registry, e.g. {@code Reg.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, type)}. */
	public static <V, T extends V> T register(Registry<V> registry, ResourceLocation id, T value) {
		RegPlatform.register(registry, id, () -> value);
		return value;
	}

	/**
	 * Any registry, built from a factory (Forge: inside RegisterEvent). A separate name from {@link #register} so a
	 * lambda never matches both.
	 */
	public static <V, T extends V> RegEntry<T> entry(Registry<V> registry, ResourceLocation id, Supplier<T> factory) {
		return lazy(registry, id, new RegEntry<>(factory));
	}

	/** An item built from a factory; the entry is also an ItemLike once registered. */
	public static <T extends Item> ItemEntry<T> item(ResourceLocation id, Supplier<T> factory) {
		return lazy(BuiltInRegistries.ITEM, id, new ItemEntry<>(factory));
	}

	/**
	 * A block and its BlockItem under the same id: {@code Reg.block(id, MyBlock::new, () -> BlockBehaviour.Properties.of()...)}.
	 * The item is {@code entry.item()}; the entry itself also works as the ItemLike.
	 */
	public static <B extends Block> BlockEntry<B> block(ResourceLocation id, Function<BlockBehaviour.Properties, B> factory, Supplier<BlockBehaviour.Properties> properties) {
		return block(id, factory, properties, Item.Properties::new);
	}

	/** The same with the item's own properties (stack size, rarity...). */
	public static <B extends Block> BlockEntry<B> block(ResourceLocation id, Function<BlockBehaviour.Properties, B> factory, Supplier<BlockBehaviour.Properties> properties,
			Supplier<Item.Properties> itemProperties) {
		BlockEntry<B> entry = lazy(BuiltInRegistries.BLOCK, id, new BlockEntry<>(() -> factory.apply(properties.get())));
		entry.item(item(id, () -> new BlockItem(entry.get(), itemProperties.get())));
		return entry;
	}

	public static <T extends Entity> EntityType<T> entity(ResourceLocation id, EntityType<T> type) {
		return register(BuiltInRegistries.ENTITY_TYPE, id, type);
	}

	public static <T extends Entity> RegEntry<EntityType<T>> entity(ResourceLocation id, Supplier<EntityType<T>> factory) {
		return lazy(BuiltInRegistries.ENTITY_TYPE, id, new RegEntry<>(factory));
	}

	/** A living entity with its default attributes (Fabric: FabricDefaultAttributeRegistry, Forge: EntityAttributeCreationEvent). */
	public static <T extends LivingEntity> EntityType<T> entity(ResourceLocation id, EntityType<T> type, Supplier<AttributeSupplier.Builder> attributes) {
		entity(id, type);
		RegPlatform.attributes(() -> type, attributes);
		return type;
	}

	public static <T extends LivingEntity> RegEntry<EntityType<T>> entity(ResourceLocation id, Supplier<EntityType<T>> factory, Supplier<AttributeSupplier.Builder> attributes) {
		RegEntry<EntityType<T>> entry = entity(id, factory);
		RegPlatform.attributes(entry, attributes);
		return entry;
	}

	/** A menu type built from a factory: {@code Reg.menu(id, () -> new MenuType<>(MyMenu::new, ...))}. */
	public static <M extends AbstractContainerMenu> RegEntry<MenuType<M>> menu(ResourceLocation id, Supplier<MenuType<M>> factory) {
		return lazy(BuiltInRegistries.MENU, id, new RegEntry<>(factory));
	}

	/**
	 * A builder for a creative tab of the mod's own. Register it with
	 * {@code Reg.entry(BuiltInRegistries.CREATIVE_MODE_TAB, id, () -> Reg.creativeTab().title(...).icon(...).displayItems(...).build())}.
	 */
	public static CreativeModeTab.Builder creativeTab() {
		return RegPlatform.creativeTab();
	}

	/** Puts the items in the creative tab right after {@code after}, in this order. Item entries work here too. */
	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, ItemLike... items) {
		creativeAfter(tab, after, () -> Arrays.stream(items).map(ItemStack::new).toList());
	}

	/** The same with stacks, asked for only when the tab is built. */
	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
		RegPlatform.creativeAfter(tab, after, stacks);
	}

	/** A game rule; 26.3 has the same with an Identifier and GameRuleCategory. Call from the initializer. */
	public static GameRules.Key<GameRules.BooleanValue> gameRule(String name, GameRules.Category category, boolean defaultValue) {
		return RegPlatform.booleanRule(name, category, defaultValue);
	}

	/** 1.20.1 only. */
	public static GameRules.Key<GameRules.IntegerValue> gameRule(String name, GameRules.Category category, int defaultValue) {
		return RegPlatform.intRule(name, category, defaultValue);
	}

	private static <V, T extends V, E extends RegEntry<T>> E lazy(Registry<V> registry, ResourceLocation id, E entry) {
		RegPlatform.register(registry, id, entry::create);
		return entry;
	}
}
