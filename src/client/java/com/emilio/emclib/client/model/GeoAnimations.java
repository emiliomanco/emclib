package com.emilio.emclib.client.model;

import java.util.Collections;
import java.util.Map;

/** The animations of one ".animation.json" file, by name. Only rotation and position, linear interpolation. */
public final class GeoAnimations {
	public static final GeoAnimations EMPTY = new GeoAnimations(Collections.emptyMap());

	final Map<String, Animation> byName;

	GeoAnimations(Map<String, Animation> byName) {
		this.byName = byName;
	}

	public Animation get(String name) {
		return this.byName.get(name);
	}

	public enum Loop {
		/** Plays once, then the model goes back to its rest pose. */
		ONCE,
		LOOP,
		/** Plays once and stays on the last frame. */
		HOLD
	}

	public static final class Animation {
		final String name;
		final float length;
		final Loop loop;
		/** By bone name. */
		final Map<String, BoneTrack> tracks;

		Animation(String name, float length, Loop loop, Map<String, BoneTrack> tracks) {
			this.name = name;
			this.length = length;
			this.loop = loop;
			this.tracks = tracks;
		}

		public String name() {
			return this.name;
		}

		public float length() {
			return this.length;
		}

		public Loop loop() {
			return this.loop;
		}

		/** Seconds into the animation for a time since it started, or -1 once a {@link Loop#ONCE} animation is over. */
		float localTime(double elapsed) {
			if (this.length <= 0) {
				return 0;
			}
			return switch (this.loop) {
				case LOOP -> (float) (elapsed % this.length);
				case HOLD -> (float) Math.min(elapsed, this.length);
				case ONCE -> elapsed > this.length ? -1 : (float) elapsed;
			};
		}

		boolean finished(double elapsed) {
			return this.loop != Loop.LOOP && elapsed >= this.length;
		}
	}

	record BoneTrack(Channel rotation, Channel position) {
	}

	/** Keyframes of x, y, z. A single frame is a constant. */
	static final class Channel {
		final float[] times;
		final float[] values;

		Channel(float[] times, float[] values) {
			this.times = times;
			this.values = values;
		}

		float lastTime() {
			return this.times.length == 0 ? 0 : this.times[this.times.length - 1];
		}

		void sample(float time, float[] out) {
			int n = this.times.length;
			if (n == 1 || time <= this.times[0]) {
				out[0] = this.values[0];
				out[1] = this.values[1];
				out[2] = this.values[2];
				return;
			}
			if (time >= this.times[n - 1]) {
				int i = (n - 1) * 3;
				out[0] = this.values[i];
				out[1] = this.values[i + 1];
				out[2] = this.values[i + 2];
				return;
			}
			int k = 1;
			while (this.times[k] < time) {
				k++;
			}
			float t0 = this.times[k - 1];
			float t1 = this.times[k];
			float f = t1 > t0 ? (time - t0) / (t1 - t0) : 1;
			int a = (k - 1) * 3;
			int b = k * 3;
			out[0] = this.values[a] + (this.values[b] - this.values[a]) * f;
			out[1] = this.values[a + 1] + (this.values[b + 1] - this.values[a + 1]) * f;
			out[2] = this.values[a + 2] + (this.values[b + 2] - this.values[a + 2]) * f;
		}
	}
}
