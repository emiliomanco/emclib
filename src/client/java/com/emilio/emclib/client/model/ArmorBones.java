package com.emilio.emclib.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;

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

	/** Copies the wearer's pose into the armor bones and hides the ones of other slots. */
	static void apply(Pose pose, HumanoidModel<?> wearer, EquipmentSlot slot) {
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
			switch (name) {
				case HEAD -> { part = wearer.head; dx = 0; dy = 0; }
				case BODY -> { part = wearer.body; dx = 0; dy = 0; }
				case RIGHT_ARM -> { part = wearer.rightArm; dx = 5; dy = 2; }
				case LEFT_ARM -> { part = wearer.leftArm; dx = -5; dy = 2; }
				case RIGHT_LEG, RIGHT_BOOT -> { part = wearer.rightLeg; dx = 2; dy = 12; }
				default -> { part = wearer.leftLeg; dx = -2; dy = 12; }
			}
			pose.rot[i * 3] = -part.xRot;
			pose.rot[i * 3 + 1] = -part.yRot;
			pose.rot[i * 3 + 2] = part.zRot;
			pose.pos[i * 3] = part.x + dx;
			pose.pos[i * 3 + 1] = dy - part.y;
			pose.pos[i * 3 + 2] = part.z;
			// 26.3 bakes baby and husk sizes into the parts' scale; 1.20.1 leaves it at 1 here.
			pose.scale[i * 3] = part.xScale;
			pose.scale[i * 3 + 1] = part.yScale;
			pose.scale[i * 3 + 2] = part.zScale;
		}
	}
}
