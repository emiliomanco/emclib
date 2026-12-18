package com.emilio.emclib.client.model;

import com.emilio.emclib.client.mixin.model.ModelPartAccessor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.List;

/** Bone names an armor model uses, and how each follows the wearer's humanoid model. */
final class ArmorBones {
	static final String HEAD = "armorHead";
	static final String BODY = "armorBody";
	static final String RIGHT_ARM = "armorRightArm";
	static final String LEFT_ARM = "armorLeftArm";
	static final String RIGHT_LEG = "armorRightLeg";
	static final String LEFT_LEG = "armorLeftLeg";
	static final String RIGHT_BOOT = "armorRightBoot";
	static final String LEFT_BOOT = "armorLeftBoot";
	private static final String[] ALL = {HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG, RIGHT_BOOT, LEFT_BOOT};

	private ArmorBones() {
	}

	static boolean shown(String bone, EquipmentSlot slot) {
		return switch (slot) {
			case HEAD -> bone.equals(HEAD);
			case CHEST -> bone.equals(BODY) || bone.equals(RIGHT_ARM) || bone.equals(LEFT_ARM);
			case LEGS -> bone.equals(RIGHT_LEG) || bone.equals(LEFT_LEG);
			case FEET -> bone.equals(RIGHT_BOOT) || bone.equals(LEFT_BOOT);
			default -> false;
		};
	}

	/**
	 * Copies the wearer's pose into the armor bones and hides the ones of other slots. The armor is made for the adult
	 * humanoid; the model root's transform (the husk's 1.0625 size) and each part's scale are followed, and a part
	 * smaller than the adult one (26.3 babies have their own, smaller model) gets the armor fitted to its box.
	 */
	static void apply(Pose pose, HumanoidModel<?> wearer, EquipmentSlot slot) {
		ModelPart root = wearer.root();
		for (String name : ALL) {
			GeoModel.Bone bone = pose.model.bone(name).orElse(null);
			if (bone == null) {
				continue;
			}
			int i = bone.index;
			if (!shown(name, slot)) {
				pose.hidden[i] = true;
				continue;
			}
			ModelPart part;
			float dx;
			float dy;
			float[] box;
			switch (name) {
				case HEAD -> { part = wearer.head; dx = 0; dy = 0; box = HEAD_BOX; }
				case BODY -> { part = wearer.body; dx = 0; dy = 0; box = BODY_BOX; }
				case RIGHT_ARM -> { part = wearer.rightArm; dx = 5; dy = 2; box = RIGHT_ARM_BOX; }
				case LEFT_ARM -> { part = wearer.leftArm; dx = -5; dy = 2; box = LEFT_ARM_BOX; }
				case RIGHT_LEG, RIGHT_BOOT -> { part = wearer.rightLeg; dx = 2; dy = 12; box = LEG_BOX; }
				default -> { part = wearer.leftLeg; dx = -2; dy = 12; box = LEG_BOX; }
			}
			float x = root.x + root.xScale * part.x;
			float y = root.y + root.yScale * part.y;
			float z = root.z + root.zScale * part.z;
			float sx = root.xScale * part.xScale;
			float sy = root.yScale * part.yScale;
			float sz = root.zScale * part.zScale;
			pose.rot[i * 3] = -part.xRot;
			pose.rot[i * 3 + 1] = -part.yRot;
			pose.rot[i * 3 + 2] = part.zRot;
			pose.pos[i * 3] = x + dx;
			pose.pos[i * 3 + 1] = dy - y;
			pose.pos[i * 3 + 2] = z;
			float[] own = ownBox(part);
			if (own != null && own[4] - own[1] < box[4] - box[1] - 1) {
				// Fit the adult box onto the part's own: scale per axis, then move its corner onto the part's corner.
				float fx = (own[3] - own[0]) / (box[3] - box[0]);
				float fy = (own[4] - own[1]) / (box[4] - box[1]);
				float fz = (own[5] - own[2]) / (box[5] - box[2]);
				pose.shift[i * 3] = sx * (own[0] - fx * box[0]);
				pose.shift[i * 3 + 1] = -sy * (own[1] - fy * box[1]);
				pose.shift[i * 3 + 2] = sz * (own[2] - fz * box[2]);
				sx *= fx;
				sy *= fy;
				sz *= fz;
			}
			pose.scale[i * 3] = sx;
			pose.scale[i * 3 + 1] = sy;
			pose.scale[i * 3 + 2] = sz;
		}
	}

	// The adult humanoid's boxes around each part's pivot, model pixels (y down): min x, y, z, max x, y, z.
	private static final float[] HEAD_BOX = {-4, -8, -4, 4, 0, 4};
	private static final float[] BODY_BOX = {-4, 0, -2, 4, 12, 2};
	private static final float[] RIGHT_ARM_BOX = {-3, -2, -2, 1, 10, 2};
	private static final float[] LEFT_ARM_BOX = {-1, -2, -2, 3, 10, 2};
	private static final float[] LEG_BOX = {-2, 0, -2, 2, 12, 2};

	/** The box around the part's own cubes (not its children's), or null without cubes. */
	private static float[] ownBox(ModelPart part) {
		List<ModelPart.Cube> cubes = ((ModelPartAccessor) (Object) part).emclib$cubes();
		if (cubes.isEmpty()) {
			return null;
		}
		float[] b = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
		for (ModelPart.Cube cube : cubes) {
			b[0] = Math.min(b[0], cube.minX);
			b[1] = Math.min(b[1], cube.minY);
			b[2] = Math.min(b[2], cube.minZ);
			b[3] = Math.max(b[3], cube.maxX);
			b[4] = Math.max(b[4], cube.maxY);
			b[5] = Math.max(b[5], cube.maxZ);
		}
		return b;
	}
}
