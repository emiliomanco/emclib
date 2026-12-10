package com.emilio.emclib.event;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A hook other mods may listen to. The combiner turns the listeners into the one the firing code calls, so each event
 * decides how answers add up (any true, all true, first non-null...).
 */
public final class Event<T> {
	private final Function<List<T>, T> combiner;
	private final List<T> listeners = new ArrayList<>();
	private volatile T invoker;

	private Event(Function<List<T>, T> combiner) {
		this.combiner = combiner;
		this.invoker = combiner.apply(List.of());
	}

	public static <T> Event<T> create(Function<List<T>, T> combiner) {
		return new Event<>(combiner);
	}

	public synchronized void register(T listener) {
		this.listeners.add(listener);
		this.invoker = this.combiner.apply(List.copyOf(this.listeners));
	}

	public boolean hasListeners() {
		return !this.listeners.isEmpty();
	}

	public T invoker() {
		return this.invoker;
	}
}
