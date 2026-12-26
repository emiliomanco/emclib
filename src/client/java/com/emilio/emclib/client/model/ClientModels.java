package com.emilio.emclib.client.model;

import com.emilio.emclib.EmcLib;
import com.emilio.emclib.client.event.ClientEvents;
import com.emilio.emclib.client.event.RenderEvents;
import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.client.registry.ClientReg;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.io.Reader;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Bedrock models drawn by EMCLib: entities, block entities, items and armor. Register from the client initializer (Forge:
 * the mod constructor). Items need nothing from EMCLib: no interface, no base class. On 26.3 an item drawn here uses
 * {@code "type": "minecraft:special"} in {@code assets/<mod>/items/<item>.json} with {@code "model": {"type": "emclib:model"}},
 * and its "base" model keeps the "display" transforms.
 */
public final class ClientModels {
	private static final List<ModelDef<?>> DEFS = new CopyOnWriteArrayList<>();
	private static final List<ItemModel> ITEMS = new CopyOnWriteArrayList<>();
	private static final List<ArmorModel> ARMORS = new CopyOnWriteArrayList<>();
	private static final List<WornModel> WORN = new CopyOnWriteArrayList<>();
	private static volatile Map<Item, ModelDef<ItemStack>> itemMap;
	private static volatile Map<Item, ModelDef<ItemStack>[]> armorMap;
	private static final Map<Object, AnimState> ANIMATIONS = new WeakHashMap<>();
	private static long ticks;
	private static boolean initialized;

	private ClientModels() {
	}

	/** Called once by EMCLib's client initializer. */
	public static synchronized void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		ClientEvents.END_TICK.register(client -> {
			if (!client.isPaused()) {
				ticks++;
			}
		});
		RenderEvents.EXTRACT.register((entity, state, partialTick) -> {
			if (state instanceof HumanoidRenderState && entity instanceof LivingEntity living) {
				for (WornModel worn : WORN) {
					ItemStack stack = worn.stack.apply(living);
					ModelData.set(state, worn.key, stack.isEmpty() ? null : stack.copy());
				}
			}
		});
		ClientPlatform.reloadListener(EmcLib.id("models"), ClientModels::reload);
		com.emilio.emclib.client.mixin.model.SpecialModelRenderersAccessor.emclib$idMapper().put(EmcLib.id("model"), ModelItemRenderer.Unbaked.MAP_CODEC);
	}

	// ---------------------------------------------------------------- registration

	public static <T extends Entity> void entity(Supplier<? extends EntityType<? extends T>> type, ModelDef<T> def) {
		add(def);
		ClientReg.entityRenderer(type, context -> new ModelEntityRenderer<>(context, def));
	}

	public static <T extends Entity> void entity(EntityType<? extends T> type, ModelDef<T> def) {
		entity(() -> type, def);
	}

	public static <T extends BlockEntity> void block(Supplier<? extends BlockEntityType<? extends T>> type, ModelDef<T> def) {
		add(def);
		ClientReg.blockEntityRenderer(type, context -> new ModelBlockRenderer<T>(def));
	}

	public static <T extends BlockEntity> void block(BlockEntityType<? extends T> type, ModelDef<T> def) {
		block(() -> type, def);
	}

	/** The item in hands, inventory, frames and on the ground. */
	public static void item(Supplier<? extends Item> item, ModelDef<ItemStack> def) {
		add(def);
		ITEMS.add(new ItemModel(item, def));
		itemMap = null;
	}

	/** The item worn in {@code slot}. The vanilla armor of that item is not drawn. */
	public static void armor(Supplier<? extends Item> item, EquipmentSlot slot, ModelDef<ItemStack> def) {
		add(def);
		ARMORS.add(new ArmorModel(item, slot, def));
		armorMap = null;
	}

	/**
	 * Something worn outside the vanilla armor slots, on any humanoid that shows armor. {@code stack} is what the entity
	 * wears (empty for nothing), drawn on the bones of {@code slot} along with the vanilla armor; {@code model} may
	 * return null to draw nothing. Its models have to be registered: with {@code armor}, or with {@link #load}.
	 */
	public static void worn(Function<LivingEntity, ItemStack> stack, EquipmentSlot slot, Function<ItemStack, ModelDef<ItemStack>> model) {
		WORN.add(new WornModel(stack, slot, model, ModelData.key()));
	}

	/** Loads a model that is only drawn by hand or through {@link #worn}. */
	public static void load(ModelDef<?> def) {
		add(def);
	}

	private static void add(ModelDef<?> def) {
		if (!DEFS.contains(def)) {
			DEFS.add(def);
		}
	}

	// ---------------------------------------------------------------- queries

	/** True once a non-looping animation of this object (block entity or entity) reached its end. */
	public static boolean animationFinished(Object object) {
		AnimState state = ANIMATIONS.get(object);
		return state != null && state.finished;
	}

	/** Seconds of game time on the client; stops while the game is paused. */
	public static double time(float partialTick) {
		return (ticks + partialTick) / 20.0;
	}

	@SuppressWarnings("unchecked")
	static ModelDef<ItemStack> itemDef(Item item) {
		Map<Item, ModelDef<ItemStack>> map = itemMap;
		if (map == null) {
			map = new IdentityHashMap<>();
			for (ItemModel model : ITEMS) {
				map.put(model.item.get(), model.def);
			}
			itemMap = map;
		}
		return map.get(item);
	}

	@SuppressWarnings("unchecked")
	static ModelDef<ItemStack> armorDef(Item item, EquipmentSlot slot) {
		Map<Item, ModelDef<ItemStack>[]> map = armorMap;
		if (map == null) {
			map = new IdentityHashMap<>();
			for (ArmorModel model : ARMORS) {
				map.computeIfAbsent(model.item.get(), k -> new ModelDef[EquipmentSlot.values().length])[model.slot.ordinal()] = model.def;
			}
			armorMap = map;
		}
		ModelDef<ItemStack>[] defs = map.get(item);
		return defs == null ? null : defs[slot.ordinal()];
	}

	// ---------------------------------------------------------------- posing

	/** Fills {@code pose} for one draw. {@code key} keeps the animation's start time; null plays from the game's clock. */
	static <T> void fill(ModelDef<T> def, T object, Object key, float partialTick, Pose pose) {
		GeoModel model = def.model;
		pose.reset(model);
		if (def.animation != null) {
			String name = def.animation.apply(object);
			GeoAnimations.Animation animation = name == null ? null : def.animations.get(name);
			double now = time(partialTick);
			double elapsed = now;
			if (key != null) {
				AnimState state = ANIMATIONS.computeIfAbsent(key, k -> new AnimState());
				if (!java.util.Objects.equals(state.name, name)) {
					state.name = name;
					state.start = now;
				}
				elapsed = Math.max(0, now - state.start);
				state.finished = animation != null && animation.finished(elapsed);
			}
			if (animation != null) {
				animate(model, animation, elapsed, pose);
			}
		}
		if (def.boneColor != null || def.boneVisible != null) {
			for (GeoModel.Bone bone : model.bones) {
				if (def.boneColor != null) {
					pose.color[bone.index] = def.boneColor.color(object, bone.name);
				}
				if (def.boneVisible != null && !def.boneVisible.visible(object, bone.name)) {
					pose.hidden[bone.index] = true;
				}
			}
		}
	}

	private static final float[] SAMPLE = new float[3];

	private static void animate(GeoModel model, GeoAnimations.Animation animation, double elapsed, Pose pose) {
		float t = animation.localTime(elapsed);
		if (t < 0) {
			return;
		}
		for (Map.Entry<String, GeoAnimations.BoneTrack> entry : animation.tracks.entrySet()) {
			GeoModel.Bone bone = model.bone(entry.getKey()).orElse(null);
			if (bone == null) {
				continue;
			}
			int i = bone.index * 3;
			GeoAnimations.BoneTrack track = entry.getValue();
			if (track.rotation() != null) {
				track.rotation().sample(t, SAMPLE);
				pose.rot[i] += (float) Math.toRadians(-SAMPLE[0]);
				pose.rot[i + 1] += (float) Math.toRadians(-SAMPLE[1]);
				pose.rot[i + 2] += (float) Math.toRadians(SAMPLE[2]);
			}
			if (track.position() != null) {
				track.position().sample(t, SAMPLE);
				pose.pos[i] += SAMPLE[0];
				pose.pos[i + 1] += SAMPLE[1];
				pose.pos[i + 2] += SAMPLE[2];
			}
		}
	}

	// ---------------------------------------------------------------- drawing

	static float partialTick() {
		return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	/** A pose ready to be drawn later, for this object, as it is now. */
	static <T> Pose pose(ModelDef<T> def, T object, Object key, float partialTick) {
		Pose pose = new Pose();
		fill(def, object, key, partialTick, pose);
		return pose;
	}

	/**
	 * Draws armor by hand, from a render layer of the mod: the bones of {@code slot} follow {@code wearer}, which must
	 * already be posed for this entity (true inside a layer's {@code submit}). The pose is read now, so the later drawing
	 * is right even when other entities are posed in between. Gloves use the chest slot: their model only has the arm bones.
	 */
	public static void drawArmor(ModelDef<ItemStack> def, ItemStack stack, HumanoidModel<?> wearer, EquipmentSlot slot, PoseStack poseStack,
			SubmitNodeCollector collector, int light) {
		Pose pose = pose(def, stack, null, partialTick());
		ArmorBones.apply(pose, wearer, slot);
		poseStack.pushPose();
		poseStack.translate(0, 1.5f, 0);
		poseStack.scale(-1, -1, 1);
		submit(pose, def.renderType.apply(def.textureOf(stack)), stack.hasFoil(), poseStack, collector, light, OverlayTexture.NO_OVERLAY, -1);
		poseStack.popPose();
	}

	/** From the armor layer mixin. True when EMCLib drew the piece. */
	public static boolean renderArmorPiece(ItemStack stack, EquipmentSlot slot, HumanoidModel<?> wearer, HumanoidRenderState state, PoseStack poseStack,
			SubmitNodeCollector collector, int light) {
		if (stack.isEmpty()) {
			return false;
		}
		ModelDef<ItemStack> def = armorDef(stack.getItem(), slot);
		if (def == null) {
			return false;
		}
		drawArmor(def, stack, wearer, slot, poseStack, collector, light);
		return true;
	}

	/** From the armor layer mixin. */
	public static void renderWorn(HumanoidModel<?> wearer, HumanoidRenderState state, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		for (WornModel worn : WORN) {
			ItemStack stack = ModelData.get(state, worn.key);
			ModelDef<ItemStack> def = stack == null ? null : worn.model.apply(stack);
			if (def != null) {
				drawArmor(def, stack, wearer, worn.slot, poseStack, collector, light);
			}
		}
	}

	/** Queues the model, and the enchantment glint over it when {@code foil}. */
	static void submit(Pose pose, RenderType renderType, boolean foil, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int tint) {
		collector.submitCustomGeometry(poseStack, renderType, (base, buffer) -> GeoRender.render(pose, base, buffer, light, overlay, tint));
		if (foil) {
			collector.submitCustomGeometry(poseStack, RenderTypes.trimmedArmorGlint(), (base, buffer) -> GeoRender.render(pose, base, buffer, light, overlay, -1));
		}
	}

	// ---------------------------------------------------------------- loading

	static void reload(ResourceManager resources) {
		for (ModelDef<?> def : DEFS) {
			def.model = load(resources, def.modelFile, true, GeoModel.EMPTY, GeoLoader::model);
			def.animations = load(resources, def.animationFile, false, GeoAnimations.EMPTY, GeoLoader::animations);
		}
		ANIMATIONS.clear();
	}

	private static <R> R load(ResourceManager resources, Identifier file, boolean required, R fallback, java.util.function.Function<Reader, R> parser) {
		Optional<Resource> resource = resources.getResource(file);
		if (resource.isEmpty()) {
			if (required) {
				EmcLib.LOGGER.warn("EMCLib: missing model {}", file);
			}
			return fallback;
		}
		try (Reader reader = resource.get().openAsReader()) {
			return parser.apply(reader);
		} catch (Exception e) {
			EmcLib.LOGGER.warn("EMCLib: could not read {}: {}", file, e.toString());
			return fallback;
		}
	}

	private static final class AnimState {
		String name;
		double start;
		boolean finished;
	}

	private record ItemModel(Supplier<? extends Item> item, ModelDef<ItemStack> def) {
	}

	private record WornModel(Function<LivingEntity, ItemStack> stack, EquipmentSlot slot, Function<ItemStack, ModelDef<ItemStack>> model,
			ModelData.Key<ItemStack> key) {
	}

	private record ArmorModel(Supplier<? extends Item> item, EquipmentSlot slot, ModelDef<ItemStack> def) {
	}
}
