package com.emilio.emclib.client.screen;

import com.emilio.emclib.client.settings.ClientSettings;
import com.emilio.emclib.settings.ConfigFile;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A settings screen: a scrolling list with a caption on the left of each row and its control on the right, and an
 * optional button that puts the defaults back. With a {@link ConfigFile} the changes are saved when the screen closes,
 * or sent to the server when the settings are its own and this player may change them.
 */
public abstract class SettingsScreen extends OptionsSubScreen {
	private final @Nullable ConfigFile<?> file;
	/** Whether this player may change what is on the screen. */
	protected final boolean editable;
	private String before = "";
	/** Whether the rows being added now can be changed: not under a setting that switches them off. */
	private boolean on = true;
	/** The settings rows hang on, and what each was when the rows were made; when one changes they are made again. */
	private final List<BooleanSupplier> conditions = new ArrayList<>();
	private final List<Boolean> seen = new ArrayList<>();
	/** Where the list of the screen this one replaces was scrolled to. */
	private double scrollTo = -1.0;

	/** @param file what the screen edits, or null when the subclass stores the values itself */
	protected SettingsScreen(Screen lastScreen, Component title, @Nullable ConfigFile<?> file, boolean editable) {
		super(lastScreen, Minecraft.getInstance().options, title);
		this.file = file;
		this.editable = editable;
	}

	/** Whether this player may change a mod's server settings: always on their own world, only operators on a server. */
	public static boolean canEdit(String modId) {
		ClientSettings.Handle handle = ClientSettings.handle(modId);
		return handle == null || handle.canEdit();
	}

	protected abstract void addRows();

	/** A fresh copy of this screen, shown after a reset or when a setting that switches others is changed. */
	protected abstract Screen reopen();

	/** Puts this screen's values back to their defaults, or null when it has no such button. */
	protected @Nullable Runnable resetter() {
		return null;
	}

	@Override
	protected final void addOptions() {
		if (file != null) {
			before = file.json();
		}
		conditions.clear();
		seen.clear();
		on = true;
		addRows();
	}

	@Override
	protected void init() {
		super.init();
		if (scrollTo >= 0.0) {
			this.list.setScrollAmount(scrollTo);
			scrollTo = -1.0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		for (int i = 0; i < conditions.size(); i++) {
			if (conditions.get(i).getAsBoolean() != seen.get(i)) {
				showAgain();
				return;
			}
		}
	}

	/** Replaces this screen with a fresh copy, the list left where it was. */
	protected final void showAgain() {
		Screen next = reopen();
		if (next instanceof SettingsScreen screen) {
			screen.scrollTo = this.list.scrollAmount();
		}
		open(next);
	}

	@Override
	protected void addFooter() {
		Runnable reset = resetter();
		if (reset == null) {
			super.addFooter();
			return;
		}
		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		footer.addChild(resetButton(reset));
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).width(150).build());
	}

	private Button resetButton(Runnable reset) {
		Button button = Button.builder(Component.translatableWithFallback("emclib.settings.reset", "Reset Defaults"), b -> {
			reset.run();
			open(reopen());
		}).width(150).build();
		button.active = editable;
		return button;
	}

	@Override
	public void removed() {
		super.removed();
		if (file != null) {
			file.commit(before);
			before = file.json();
		}
	}

	private void open(Screen screen) {
		this.minecraft.gui.setScreen(screen);
	}

	/** Rows that only count while a setting allows them: dark, and fixed as they are, while it does not. */
	protected final void when(BooleanSupplier condition, Runnable rows) {
		boolean value = condition.getAsBoolean();
		conditions.add(condition);
		seen.add(value);
		boolean outer = on;
		on = outer && value;
		try {
			rows.run();
		} finally {
			on = outer;
		}
	}

	/** Whether the rows being added now can be changed. */
	protected final boolean active() {
		return editable && on;
	}

	private StringWidget caption(Component text) {
		return new StringWidget(150, 20, on ? text : text.copy().withStyle(ChatFormatting.DARK_GRAY), this.font);
	}

	/** A title over the rows that follow it. */
	protected final void heading(Component text) {
		this.list.addBig(new StringWidget(310, 20, text.copy().withStyle(ChatFormatting.YELLOW), this.font));
	}

	/** Any control on the right of a caption; it is switched off with the rest of the rows. */
	protected final void row(Component label, AbstractWidget control) {
		control.active = control.active && active();
		this.list.addSmall(caption(label), control);
	}

	/** Two controls side by side, each with its own text (a {@link SettingSlider}, a {@link NumberBox}...); the second may be null. */
	protected final void pair(AbstractWidget left, @Nullable AbstractWidget right) {
		left.active = left.active && active();
		if (right == null) {
			this.list.addBig(left);
			return;
		}
		right.active = right.active && active();
		this.list.addSmall(left, right);
	}

	/** Caption on the left, ON/OFF on the right. */
	protected final void toggle(Component label, boolean value, Consumer<Boolean> setter) {
		row(label, CycleButton.onOffBuilder(value).displayOnlyValue().create(0, 0, 150, 20, label, (b, v) -> setter.accept(v)));
	}

	/** Caption on the left, one of several named choices on the right. */
	protected final <T> void cycle(Component label, List<T> values, T value, Function<T, Component> names, Consumer<T> setter) {
		cycle(label, values, value, names, setter, null);
	}

	/** As above, with a few more words under the mouse. */
	protected final <T> void cycle(Component label, List<T> values, T value, Function<T, Component> names, Consumer<T> setter, @Nullable Component tip) {
		CycleButton<T> button = CycleButton.builder(names, value).withValues(values).displayOnlyValue()
				.create(0, 0, 150, 20, label, (b, v) -> setter.accept(v));
		if (tip != null) {
			button.setTooltip(Tooltip.create(tip));
		}
		row(label, button);
	}

	/** Caption on the left, an Edit... button opening another screen on the right. It also opens for players who can only look. */
	protected final void edit(Component label, Supplier<Screen> screen) {
		Button button = Button.builder(Component.translatableWithFallback("emclib.settings.edit", "Edit..."), b -> open(screen.get())).width(150).build();
		button.active = on;
		this.list.addSmall(caption(label), button);
	}

	/** A typed number across the whole row. Returned to give it a unit. */
	protected final NumberBox number(Component label, double value, boolean decimals, double min, double max, DoubleConsumer setter) {
		NumberBox box = new NumberBox(this.font, 310, label, value, decimals, min, max, active(), setter);
		this.list.addBig(box);
		return box;
	}
}
