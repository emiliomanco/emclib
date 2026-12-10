package com.emilio.emclib.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Rows of one wide widget, two narrow ones, or a section caption, like the game's own option lists. */
public final class RowList extends ContainerObjectSelectionList<RowList.Row> {
	public RowList(Minecraft minecraft, int width, int height, int top, int bottom) {
		super(minecraft, width, height, top, bottom, 25);
		this.centerListVertically = false;
	}

	public void addHeader(Component text) {
		this.addEntry(new Row(List.of(), text));
	}

	public void addBig(AbstractWidget widget) {
		widget.setWidth(310);
		this.addEntry(new Row(List.of(widget), null));
	}

	public void addSmall(AbstractWidget left, @Nullable AbstractWidget right) {
		left.setWidth(150);
		List<AbstractWidget> widgets = new ArrayList<>();
		widgets.add(left);
		if (right != null) {
			right.setWidth(150);
			widgets.add(right);
		}
		this.addEntry(new Row(widgets, null));
	}

	@Override
	public int getRowWidth() {
		return 400;
	}

	@Override
	protected int getScrollbarPosition() {
		return this.width / 2 + 165;
	}

	static final class Row extends ContainerObjectSelectionList.Entry<Row> {
		private final List<AbstractWidget> widgets;
		private final @Nullable Component header;

		Row(List<AbstractWidget> widgets, @Nullable Component header) {
			this.widgets = widgets;
			this.header = header;
		}

		@Override
		public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partial) {
			int center = left + width / 2;
			if (this.header != null) {
				graphics.drawCenteredString(Minecraft.getInstance().font, this.header, center, top + 6, 0xFFFFFFFF);
				return;
			}
			int x = center - 155;
			for (AbstractWidget widget : this.widgets) {
				widget.setX(x);
				widget.setY(top);
				widget.render(graphics, mouseX, mouseY, partial);
				x += 160;
			}
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return this.widgets;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return this.widgets;
		}
	}
}
