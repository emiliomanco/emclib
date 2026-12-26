package com.emilio.emclib.client.model;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Extra data hung on a vanilla render state ({@code EntityRenderState}, {@code BlockEntityRenderState} and their
 * subclasses, {@code HumanoidRenderState} included), the same way on Fabric and Forge. Write it while extracting, read
 * it while submitting:
 * <pre>
 * static final ModelData.Key&lt;CompoundTag&gt; DATA = ModelData.key();
 * ModelData.set(state, DATA, tag);
 * CompoundTag tag = ModelData.get(state, DATA);
 * </pre>
 */
public final class ModelData {
	private static final AtomicInteger NEXT = new AtomicInteger();

	private ModelData() {
	}

	public static <T> Key<T> key() {
		return new Key<>(NEXT.getAndIncrement());
	}

	public static <T> void set(Object state, Key<T> key, T value) {
		Holder holder = (Holder) state;
		Object[] data = holder.emclib$data();
		if (data == null || data.length <= key.id) {
			Object[] grown = new Object[Math.max(key.id + 1, NEXT.get())];
			if (data != null) {
				System.arraycopy(data, 0, grown, 0, data.length);
			}
			data = grown;
			holder.emclib$setData(data);
		}
		data[key.id] = value;
	}

	/** Null when it was never set on this state, or when {@code state} is not a render state: models are also posed with other objects. */
	@SuppressWarnings("unchecked")
	public static <T> T get(Object state, Key<T> key) {
		Object[] data = state instanceof Holder holder ? holder.emclib$data() : null;
		return data == null || data.length <= key.id ? null : (T) data[key.id];
	}

	public static <T> T getOrDefault(Object state, Key<T> key, T fallback) {
		T value = get(state, key);
		return value != null ? value : fallback;
	}

	public static final class Key<T> {
		final int id;

		private Key(int id) {
			this.id = id;
		}
	}

	/** Added to the render states by EMCLib's mixin. */
	public interface Holder {
		Object[] emclib$data();

		void emclib$setData(Object[] data);
	}
}
