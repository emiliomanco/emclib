package com.emilio.emclib.client.mixin.screen;

import com.emilio.emclib.client.screen.EmcScreen;
import com.emilio.emclib.client.screen.ClientRows;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The wide "EMC" button in Options, right below Telemetry and Credits. Opens {@link EmcScreen}. */
@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin extends Screen {
	protected OptionsScreenMixin(Component title) {
		super(title);
	}

	@ModifyVariable(method = "init", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToContents(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
	private GridLayout.RowHelper emclib$emcButton(GridLayout.RowHelper helper) {
		if (!ClientRows.any()) {
			return helper;
		}
		Screen parent = this;
		helper.addChild(Button.builder(Component.translatableWithFallback("emclib.options.button", "EMC..."),
				button -> Minecraft.getInstance().gui.setScreen(new EmcScreen(parent))).width(310).build(), 2);
		return helper;
	}
}
