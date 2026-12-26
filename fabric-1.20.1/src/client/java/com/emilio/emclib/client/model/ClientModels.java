package com.emilio.emclib.client.model;

import com.emilio.emclib.EmcLib;
import com.emilio.emclib.client.event.ClientEvents;
import com.emilio.emclib.client.platform.ClientPlatform;
import com.emilio.emclib.client.registry.ClientReg;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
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
 * the mod constructor). Items need nothing from EMCLib: no interface, no base class. On 1.20.1 an item drawn here keeps
 * {@code "parent": "builtin/entity"} in its item model, with its "display" transforms.
 */
public final class ClientModels {
	private static final List<ModelDef<?>> DEFS = new CopyOnWriteArrayList<>();
	private static final List<ItemModel> ITEMS = new CopyOnWriteArrayList<>();
	private static final List<ArmorModel> ARMORS = new CopyOnWriteArrayList<>();
	private static final List<WornModel> WORN = new CopyOnWriteArrayList<>();
	private static volatile Map<Item, ModelDef<ItemStack>> itemMap;
	private static volatile Map<Item, ModelDef<ItemStack>[]> armorMap;
	private static final Map<Object, AnimState> ANIMATIONS = new WeakHashMap<>();
	private static final Pose SCRATCH = new Pose();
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
		ClientPlatform.reloadListener(EmcLib.id("models"), ClientModels::reload);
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
		ClientReg.blockEntityRenderer(type, context -> new ModelBlockRenderer<>(def));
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
		WORN.add(new WornModel(stack, slot, model));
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

	/** Draws a model at the pose stack's origin, with no transformation of its own. */
	public static <T> void draw(ModelDef<T> def, T object, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay, float partialTick) {
		fill(def, object, object instanceof ItemStack ? null : object, partialTick, SCRATCH);
		ResourceLocation texture = def.textureOf(object);
		GeoRender.render(SCRATCH, poseStack, buffers.getBuffer(def.renderType.apply(texture)), light, overlay, -1);
	}

	/**
	 * Draws armor by hand, from a render layer of the mod: the bones of {@code slot} follow {@code wearer}, which must
	 * already be posed for this entity. Gloves use the chest slot: their model only has the arm bones.
	 */
	public static void drawArmor(ModelDef<ItemStack> def, ItemStack stack, HumanoidModel<?> wearer, EquipmentSlot slot, PoseStack poseStack,
			MultiBufferSource buffers, int light) {
		poseStack.pushPose();
		if (wearer.young) {
			// Same as HumanoidModel's baby drawing (AgeableListModel): head 0.75 and 16 px down, the rest half size and 24 px down.
			if (slot == EquipmentSlot.HEAD) {
				poseStack.scale(0.75f, 0.75f, 0.75f);
				poseStack.translate(0, 1f, 0);
			} else {
				poseStack.scale(0.5f, 0.5f, 0.5f);
				poseStack.translate(0, 1.5f, 0);
			}
		}
		poseStack.translate(0, 1.5f, 0);
		poseStack.scale(-1, -1, 1);
		fill(def, stack, null, Minecraft.getInstance().getFrameTime(), SCRATCH);
		ArmorBones.apply(SCRATCH, wearer, slot);
		RenderType renderType = def.renderType.apply(def.textureOf(stack));
		VertexConsumer buffer = ItemRenderer.getArmorFoilBuffer(buffers, renderType, false, stack.hasFoil());
		GeoRender.render(SCRATCH, poseStack, buffer, light, OverlayTexture.NO_OVERLAY, -1);
		poseStack.popPose();
	}

	/** From the armor layer mixin. True when EMCLib drew the piece. */
	public static boolean renderArmorPiece(LivingEntity entity, EquipmentSlot slot, HumanoidModel<?> wearer, PoseStack poseStack, MultiBufferSource buffers, int light) {
		ItemStack stack = entity.getItemBySlot(slot);
		if (stack.isEmpty()) {
			return false;
		}
		ModelDef<ItemStack> def = armorDef(stack.getItem(), slot);
		if (def == null) {
			return false;
		}
		drawArmor(def, stack, wearer, slot, poseStack, buffers, light);
		return true;
	}

	/** From the armor layer mixin. */
	public static void renderWorn(LivingEntity entity, HumanoidModel<?> wearer, PoseStack poseStack, MultiBufferSource buffers, int light) {
		for (WornModel worn : WORN) {
			ItemStack stack = worn.stack.apply(entity);
			ModelDef<ItemStack> def = stack.isEmpty() ? null : worn.model.apply(stack);
			if (def != null) {
				drawArmor(def, stack, wearer, worn.slot, poseStack, buffers, light);
			}
		}
	}

	/** From the item renderer mixin. True when EMCLib drew the item. */
	public static boolean renderItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
		ModelDef<ItemStack> def = itemDef(stack.getItem());
		if (def == null) {
			return false;
		}
		poseStack.pushPose();
		poseStack.translate(0.5f, 0.51f, 0.5f);
		fill(def, stack, null, Minecraft.getInstance().getFrameTime(), SCRATCH);
		RenderType renderType = def.renderType.apply(def.textureOf(stack));
		VertexConsumer buffer = ItemRenderer.getFoilBufferDirect(buffers, renderType, true, stack.hasFoil());
		GeoRender.render(SCRATCH, poseStack, buffer, light, overlay, -1);
		poseStack.popPose();
		return true;
	}

	// ---------------------------------------------------------------- loading

	static void reload(ResourceManager resources) {
		for (ModelDef<?> def : DEFS) {
			def.model = load(resources, def.modelFile, true, GeoModel.EMPTY, GeoLoader::model);
			def.animations = load(resources, def.animationFile, false, GeoAnimations.EMPTY, GeoLoader::animations);
		}
		ANIMATIONS.clear();
	}

	private static <R> R load(ResourceManager resources, ResourceLocation file, boolean required, R fallback, java.util.function.Function<Reader, R> parser) {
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

	private record WornModel(Function<LivingEntity, ItemStack> stack, EquipmentSlot slot, Function<ItemStack, ModelDef<ItemStack>> model) {
	}

	private record ArmorModel(Supplier<? extends Item> item, EquipmentSlot slot, ModelDef<ItemStack> def) {
	}
}
