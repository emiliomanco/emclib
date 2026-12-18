package com.emilio.emclib.client.model;

/**
 * Where every bone of one model is this frame: rotation, offset, color and whether it is drawn. Filled before drawing
 * (on 26.3, while extracting) so the drawing never reads the game object.
 */
public final class Pose {
	/** Radians, per bone x, y, z. Starts at the rest rotation. */
	float[] rot = new float[0];
	/** Model pixels, per bone x, y, z; X is drawn mirrored, like an animation's position. */
	float[] pos = new float[0];
	/** Per bone x, y, z, around the bone's pivot after its rotation. Starts at 1. */
	float[] scale = new float[0];
	/** Model pixels, per bone x, y, z, moved after the rotation and before the scale (fitting armor to a smaller part). */
	float[] shift = new float[0];
	/** ARGB that multiplies the texture. */
	int[] color = new int[0];
	/** A hidden bone hides its children too. */
	boolean[] hidden = new boolean[0];
	GeoModel model = GeoModel.EMPTY;

	void reset(GeoModel model) {
		this.model = model;
		int n = model.bones.length;
		if (this.color.length < n) {
			this.rot = new float[n * 3];
			this.pos = new float[n * 3];
			this.scale = new float[n * 3];
			this.shift = new float[n * 3];
			this.color = new int[n];
			this.hidden = new boolean[n];
		}
		for (GeoModel.Bone bone : model.bones) {
			int i = bone.index;
			this.rot[i * 3] = bone.rotX;
			this.rot[i * 3 + 1] = bone.rotY;
			this.rot[i * 3 + 2] = bone.rotZ;
			this.pos[i * 3] = 0;
			this.pos[i * 3 + 1] = 0;
			this.pos[i * 3 + 2] = 0;
			this.scale[i * 3] = 1;
			this.scale[i * 3 + 1] = 1;
			this.scale[i * 3 + 2] = 1;
			this.shift[i * 3] = 0;
			this.shift[i * 3 + 1] = 0;
			this.shift[i * 3 + 2] = 0;
			this.color[i] = -1;
			this.hidden[i] = false;
		}
	}

	public GeoModel model() {
		return this.model;
	}
}
