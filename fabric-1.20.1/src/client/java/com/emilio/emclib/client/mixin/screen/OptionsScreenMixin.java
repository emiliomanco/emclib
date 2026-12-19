package com.emilio.emclib.client.mixin.screen;

import com.emilio.emclib.client.screen.EmcScreen;
import com.emilio.emclib.client.screen.ClientRows;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The wide "EMC" button in Options, right below Telemetry and Credits (above Done). Opens {@link EmcScreen}. */
@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin extends Screen {
	protected OptionsScreenMixin(Component title) {
		super(title);
	}

	@ModifyVariable(method = "init", require = 0, at = @At(value = "FIELD", target = "Lnet/minecraft/network/chat/CommonComponents;GUI_DONE:Lnet/minecraft/network/chat/Component;"))
	private GridLayout.RowHelper emclib$emcButton(GridLayout.RowHelper helper) {
		if (!ClientRows.any()) {
			return helper;
		}
		Screen parent = this;
		helper.addChild(Button.builder(Component.translatableWithFallback("emclib.options.button", "EMC..."),
				button -> Minecraft.getInstance().setScreen(new EmcScreen(parent))).width(310).build(), 2);
		return helper;
	}
}
