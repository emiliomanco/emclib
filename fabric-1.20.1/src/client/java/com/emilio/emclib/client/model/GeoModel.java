package com.emilio.emclib.client.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A Bedrock ".geo.json" model, baked once when resources load. Coordinates are already converted: X is mirrored, sizes
 * are in blocks and every cube's own rotation is baked into its vertices, so drawing only walks the bones.
 */
public final class GeoModel {
	/** Floats per quad: 4 vertices of x, y, z, u, v, then the normal and the flat-cube flags. */
	static final int QUAD = 24;
	public static final GeoModel EMPTY = new GeoModel(new Bone[0], 16, 16);

	final Bone[] bones;
	final Bone[] roots;
	private final Map<String, Bone> byName = new HashMap<>();
	private final int textureWidth;
	private final int textureHeight;

	GeoModel(Bone[] bones, int textureWidth, int textureHeight) {
		this.bones = bones;
		this.textureWidth = textureWidth;
		this.textureHeight = textureHeight;
		int roots = 0;
		for (Bone bone : bones) {
			this.byName.putIfAbsent(bone.name, bone);
			if (bone.parent == null) {
				roots++;
			}
		}
		this.roots = new Bone[roots];
		int i = 0;
		for (Bone bone : bones) {
			if (bone.parent == null) {
				this.roots[i++] = bone;
			}
		}
	}

	public Optional<Bone> bone(String name) {
		return Optional.ofNullable(this.byName.get(name));
	}

	public List<Bone> bones() {
		return Collections.unmodifiableList(java.util.Arrays.asList(this.bones));
	}

	public int boneCount() {
		return this.bones.length;
	}

	/** The size declared in the model; UVs are divided by it, never by the image's size. */
	public int textureWidth() {
		return this.textureWidth;
	}

	public int textureHeight() {
		return this.textureHeight;
	}

	public static final class Bone {
		final String name;
		final int index;
		final Bone parent;
		Bone[] children = new Bone[0];
		/** Pivot in model pixels, X already mirrored. */
		final float pivotX;
		final float pivotY;
		final float pivotZ;
		/** Rest rotation in radians, signs already converted. */
		final float rotX;
		final float rotY;
		final float rotZ;
		final float[] quads;
		final int quadCount;

		Bone(String name, int index, Bone parent, float pivotX, float pivotY, float pivotZ, float rotX, float rotY, float rotZ, float[] quads) {
			this.name = name;
			this.index = index;
			this.parent = parent;
			this.pivotX = pivotX;
			this.pivotY = pivotY;
			this.pivotZ = pivotZ;
			this.rotX = rotX;
			this.rotY = rotY;
			this.rotZ = rotZ;
			this.quads = quads;
			this.quadCount = quads.length / QUAD;
		}

		public String name() {
			return this.name;
		}

		public int index() {
			return this.index;
		}

		public Bone parent() {
			return this.parent;
		}

		public float pivotX() {
			return this.pivotX;
		}

		public float pivotY() {
			return this.pivotY;
		}

		public float pivotZ() {
			return this.pivotZ;
		}

		public float rotX() {
			return this.rotX;
		}

		public float rotY() {
			return this.rotY;
		}

		public float rotZ() {
			return this.rotZ;
		}
	}
}
