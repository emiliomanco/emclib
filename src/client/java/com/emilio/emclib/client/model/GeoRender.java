package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Draws a posed model into a vertex consumer, from inside {@code submitCustomGeometry}. Render thread only: it reuses
 * its scratch stack and vectors.
 */
final class GeoRender {
	private static final Vector4f POS = new Vector4f();
	private static final Vector3f NORMAL = new Vector3f();
	private static final PoseStack STACK = new PoseStack();

	private GeoRender() {
	}

	/** {@code tint} is ARGB and multiplies every bone's own color. */
	static void render(Pose pose, PoseStack.Pose base, VertexConsumer buffer, int light, int overlay, int tint) {
		STACK.pushPose();
		STACK.last().set(base);
		for (GeoModel.Bone root : pose.model.roots) {
			bone(root, pose, STACK, buffer, light, overlay, tint);
		}
		STACK.popPose();
	}

	private static void bone(GeoModel.Bone bone, Pose pose, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int tint) {
		int i = bone.index;
		if (pose.hidden[i]) {
			return;
		}
		poseStack.pushPose();
		float px = pose.pos[i * 3];
		float py = pose.pos[i * 3 + 1];
		float pz = pose.pos[i * 3 + 2];
		if (px != 0 || py != 0 || pz != 0) {
			poseStack.translate(-px / 16f, py / 16f, pz / 16f);
		}
		poseStack.translate(bone.pivotX / 16f, bone.pivotY / 16f, bone.pivotZ / 16f);
		float rx = pose.rot[i * 3];
		float ry = pose.rot[i * 3 + 1];
		float rz = pose.rot[i * 3 + 2];
		if (rz != 0) {
			poseStack.rotate(Axis.ZP, rz);
		}
		if (ry != 0) {
			poseStack.rotate(Axis.YP, ry);
		}
		if (rx != 0) {
			poseStack.rotate(Axis.XP, rx);
		}
		float tx = pose.shift[i * 3];
		float ty = pose.shift[i * 3 + 1];
		float tz = pose.shift[i * 3 + 2];
		if (tx != 0 || ty != 0 || tz != 0) {
			poseStack.translate(-tx / 16f, ty / 16f, tz / 16f);
		}
		float sx = pose.scale[i * 3];
		float sy = pose.scale[i * 3 + 1];
		float sz = pose.scale[i * 3 + 2];
		if (sx != 1 || sy != 1 || sz != 1) {
			poseStack.scale(sx, sy, sz);
		}
		poseStack.translate(-bone.pivotX / 16f, -bone.pivotY / 16f, -bone.pivotZ / 16f);
		if (bone.quadCount > 0) {
			quads(bone, poseStack.last().pose(), poseStack.last().normal(), buffer, light, overlay, multiply(tint, pose.color[i]));
		}
		for (GeoModel.Bone child : bone.children) {
			bone(child, pose, poseStack, buffer, light, overlay, tint);
		}
		poseStack.popPose();
	}

	private static void quads(GeoModel.Bone bone, Matrix4f matrix, Matrix3f normalMatrix, VertexConsumer buffer, int light, int overlay, int color) {
		float[] q = bone.quads;
		for (int k = 0; k < bone.quadCount; k++) {
			int o = k * GeoModel.QUAD;
			normalMatrix.transform(NORMAL.set(q[o + 20], q[o + 21], q[o + 22]));
			int flat = (int) q[o + 23];
			// A flat cube's back face would point inside out; turn it to face the same way as the front.
			if (NORMAL.x < 0 && (flat & 1) != 0) {
				NORMAL.x = -NORMAL.x;
			}
			if (NORMAL.y < 0 && (flat & 2) != 0) {
				NORMAL.y = -NORMAL.y;
			}
			if (NORMAL.z < 0 && (flat & 4) != 0) {
				NORMAL.z = -NORMAL.z;
			}
			for (int v = 0; v < 4; v++) {
				int p = o + v * 5;
				matrix.transform(POS.set(q[p], q[p + 1], q[p + 2], 1f));
				buffer.addVertex(POS.x, POS.y, POS.z, color, q[p + 3], q[p + 4], overlay, light, NORMAL.x, NORMAL.y, NORMAL.z);
			}
		}
	}

	static int multiply(int a, int b) {
		if (a == -1) {
			return b;
		}
		if (b == -1) {
			return a;
		}
		int alpha = (a >>> 24) * (b >>> 24) / 255;
		int red = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
		int green = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
		int blue = (a & 0xFF) * (b & 0xFF) / 255;
		return alpha << 24 | red << 16 | green << 8 | blue;
	}
}
