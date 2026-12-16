package com.emilio.emclib.registry;

import java.util.function.Supplier;

/**
 * Something registered through {@link Reg} from a factory. Fabric builds it right away; Forge builds it inside its
 * register event, so {@link #get()} only works after that (it always does once the game has loaded).
 */
public class RegEntry<T> implements Supplier<T> {
	private final Supplier<? extends T> factory;
	private volatile T value;

	RegEntry(Supplier<? extends T> factory) {
		this.factory = factory;
	}

	/** Builds the value the first time; called by the loader glue when the registry is open. */
	public synchronized T create() {
		if (this.value == null) {
			this.value = this.factory.get();
		}
		return this.value;
	}

	@Override
	public T get() {
		T value = this.value;
		if (value == null) {
			throw new IllegalStateException("Not registered yet: Forge builds it during its register event");
		}
		return value;
	}

	public boolean isPresent() {
		return this.value != null;
	}
}
