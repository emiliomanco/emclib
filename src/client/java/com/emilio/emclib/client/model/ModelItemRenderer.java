package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/**
 * The {@code "emclib:model"} special item model: draws the item's {@link ModelDef} from {@code ClientModels.item}. The
 * stack is read when the item is extracted; drawing only uses what was read.
 */
public final class ModelItemRenderer implements SpecialModelRenderer<ModelItemRenderer.Drawn> {
	static final ModelItemRenderer INSTANCE = new ModelItemRenderer();

	private ModelItemRenderer() {
	}

	@Override
	public Drawn extractArgument(ItemStack stack) {
		ModelDef<ItemStack> def = ClientModels.itemDef(stack.getItem());
		if (def == null) {
			return null;
		}
		return new Drawn(ClientModels.pose(def, stack, null, ClientModels.partialTick()), def.renderType.apply(def.textureOf(stack)));
	}

	@Override
	public void submit(Drawn drawn, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outlineColor) {
		if (drawn == null) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5f, 0.51f, 0.5f);
		ClientModels.submit(drawn.pose, drawn.renderType, foil, poseStack, collector, light, overlay, -1);
		poseStack.popPose();
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		output.accept(new Vector3f(0, 0, 0));
		output.accept(new Vector3f(1, 1, 1));
	}

	public record Drawn(Pose pose, RenderType renderType) {
	}

	public record Unbaked() implements SpecialModelRenderer.Unbaked<Drawn> {
		public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

		@Override
		public SpecialModelRenderer<Drawn> bake(SpecialModelRenderer.BakingContext context) {
			return INSTANCE;
		}

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}
	}
}
