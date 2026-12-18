package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.model.ModelData;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Room for {@link ModelData} on the render states. */
@Mixin({EntityRenderState.class, BlockEntityRenderState.class})
abstract class RenderStateDataMixin implements ModelData.Holder {
	@Unique
	private Object[] emclib$data;

	@Override
	public Object[] emclib$data() {
		return this.emclib$data;
	}

	@Override
	public void emclib$setData(Object[] data) {
		this.emclib$data = data;
	}
}
