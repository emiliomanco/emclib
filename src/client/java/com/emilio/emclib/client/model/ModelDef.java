package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.Optional;
import java.util.function.Function;

/**
 * A Bedrock model and how to draw it. For the id {@code mymod:locker} the files are
 * {@code assets/mymod/emclib/models/locker.geo.json} and, if it exists, {@code assets/mymod/emclib/animations/locker.animation.json}.
 * Register it with {@link ClientModels}; the files load with the other resources and reload with F3+T.
 *
 * <p>{@code T} is what is being drawn: the entity, the block entity, or the {@code ItemStack} for items and armor.
 * The functions run while drawing on 1.20.1 and while extracting the render state on 26.3, on the render thread.
 */
public final class ModelDef<T> {
	private static final Identifier MISSING = Identifier.fromNamespaceAndPath("minecraft", "textures/misc/unknown_pack.png");

	final Identifier id;
	Identifier modelFile;
	Identifier animationFile;
	Function<? super T, Identifier> texture = t -> MISSING;
	Function<Identifier, RenderType> renderType = RenderTypes::entityTranslucent;
	Function<? super T, String> animation;
	BoneColor<? super T> boneColor;
	BoneFilter<? super T> boneVisible;
	Transform<? super T> transform;
	float shadow;

	volatile GeoModel model = GeoModel.EMPTY;
	volatile GeoAnimations animations = GeoAnimations.EMPTY;

	private ModelDef(Identifier id) {
		this.id = id;
		this.modelFile = Identifier.fromNamespaceAndPath(id.getNamespace(), "emclib/models/" + id.getPath() + ".geo.json");
		this.animationFile = Identifier.fromNamespaceAndPath(id.getNamespace(), "emclib/animations/" + id.getPath() + ".animation.json");
	}

	public static <T> ModelDef<T> of(Identifier id) {
		return new ModelDef<>(id);
	}

	/** Another definition that draws the same files, with its own settings. */
	public <U> ModelDef<U> copy() {
		ModelDef<U> copy = new ModelDef<>(this.id);
		copy.modelFile = this.modelFile;
		copy.animationFile = this.animationFile;
		copy.renderType = this.renderType;
		copy.shadow = this.shadow;
		return copy;
	}

	public Identifier id() {
		return this.id;
	}

	/** Full path of the model file, when it is not in the default place. */
	public ModelDef<T> modelFile(Identifier file) {
		this.modelFile = file;
		return this;
	}

	/** Full path of the animation file, when it is not in the default place. */
	public ModelDef<T> animationFile(Identifier file) {
		this.animationFile = file;
		return this;
	}

	public ModelDef<T> texture(Identifier texture) {
		this.texture = t -> texture;
		return this;
	}

	/** Asked on every draw; it may be a texture made in memory. */
	public ModelDef<T> texture(Function<? super T, Identifier> texture) {
		this.texture = texture;
		return this;
	}

	/** From the texture; {@code RenderTypes::entityTranslucent} by default. */
	public ModelDef<T> renderType(Function<Identifier, RenderType> renderType) {
		this.renderType = renderType;
		return this;
	}

	/** Name of the animation to play now, or null for none. A new name starts from its beginning. */
	public ModelDef<T> animation(Function<? super T, String> animation) {
		this.animation = animation;
		return this;
	}

	/** ARGB that multiplies the texture of each bone. */
	public ModelDef<T> boneColor(BoneColor<? super T> color) {
		this.boneColor = color;
		return this;
	}

	/** Which bones are drawn. A hidden bone hides its children. */
	public ModelDef<T> bones(BoneFilter<? super T> visible) {
		this.boneVisible = visible;
		return this;
	}

	/** An extra transformation before the model is drawn. */
	public ModelDef<T> transform(Transform<? super T> transform) {
		this.transform = transform;
		return this;
	}

	/** Shadow radius when drawn as an entity. */
	public ModelDef<T> shadow(float radius) {
		this.shadow = radius;
		return this;
	}

	/** The model as loaded now; empty until resources load. */
	public GeoModel model() {
		return this.model;
	}

	public Optional<GeoModel.Bone> bone(String name) {
		return this.model.bone(name);
	}

	public GeoAnimations animations() {
		return this.animations;
	}

	Identifier textureOf(T object) {
		Identifier texture = this.texture.apply(object);
		return texture != null ? texture : MISSING;
	}

	@FunctionalInterface
	public interface BoneColor<T> {
		/** ARGB; -1 leaves the texture as it is. */
		int color(T object, String bone);
	}

	@FunctionalInterface
	public interface BoneFilter<T> {
		boolean visible(T object, String bone);
	}

	@FunctionalInterface
	public interface Transform<T> {
		/** Change {@code poseStack} before the model is drawn. */
		void apply(T object, PoseStack poseStack, float partialTick);
	}
}
