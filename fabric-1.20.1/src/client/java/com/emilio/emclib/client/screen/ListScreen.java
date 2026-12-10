package com.emilio.emclib.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A titled, scrolling list of option rows with buttons along the bottom. */
public abstract class ListScreen extends Screen {
	protected final Screen lastScreen;
	protected final Options options;
	protected RowList list;

	protected ListScreen(Screen lastScreen, Component title) {
		super(title);
		this.lastScreen = lastScreen;
		this.options = Minecraft.getInstance().options;
	}

	@Override
	protected void init() {
		this.list = new RowList(this.minecraft, this.width, this.height, 32, this.height - 32);
		this.addOptions();
		this.addWidget(this.list);
		this.addFooter();
	}

	protected abstract void addOptions();

	protected void addFooter() {
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(this.width / 2 - 100, this.height - 27, 200, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
		this.renderBackground(graphics);
		this.list.render(graphics, mouseX, mouseY, partial);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
		super.render(graphics, mouseX, mouseY, partial);
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(this.lastScreen);
	}
}
