package com.emilio.emclib.platform;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/** Forge freezes its registries early, so entries wait here until RegisterEvent. Mods are built in parallel. */
public final class RegPlatform {
	private static final List<Entry> ENTRIES = new CopyOnWriteArrayList<>();
	private static final List<Attributes> ATTRIBUTES = new CopyOnWriteArrayList<>();
	private static final List<Creative> CREATIVE = new CopyOnWriteArrayList<>();

	private RegPlatform() {
	}

	public static <V> void register(Registry<V> registry, Identifier id, Supplier<? extends V> factory) {
		ENTRIES.add(new Entry(registry.key(), id, factory));
	}

	public static void attributes(Supplier<? extends EntityType<? extends LivingEntity>> type, Supplier<AttributeSupplier.Builder> attributes) {
		ATTRIBUTES.add(new Attributes(type, attributes));
	}

	public static CreativeModeTab.Builder creativeTab() {
		return CreativeModeTab.builder();
	}

	public static void creativeAfter(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
		CREATIVE.add(new Creative(tab, after, stacks));
	}

	/** Called once while EMCLib is constructed. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void init(FMLJavaModLoadingContext context) {
		RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
			for (Entry entry : ENTRIES) {
				event.register((ResourceKey) entry.registry(), helper -> ((net.minecraftforge.registries.RegisterEvent.RegisterHelper) helper).register(entry.id(), entry.factory().get()));
			}
		});
		EntityAttributeCreationEvent.BUS.addListener(event -> {
			for (Attributes attributes : ATTRIBUTES) {
				event.put((EntityType) attributes.type().get(), attributes.builder().get().build());
			}
		});
		BuildCreativeModeTabContentsEvent.BUS.addListener(event -> {
			for (Creative creative : CREATIVE) {
				if (event.getTabKey() != creative.tab()) {
					continue;
				}
				ItemStack previous = new ItemStack(creative.after());
				for (ItemStack stack : creative.stacks().get()) {
					event.getEntries().putAfter(previous, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
					previous = stack;
				}
			}
		});
	}

	private record Entry(ResourceKey<? extends Registry<?>> registry, Identifier id, Supplier<?> factory) {
	}

	private record Attributes(Supplier<? extends EntityType<? extends LivingEntity>> type, Supplier<AttributeSupplier.Builder> builder) {
	}

	private record Creative(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends Collection<ItemStack>> stacks) {
	}
}
