package com.vibecraft.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Shared 8-pixel humanoid proportions used by every VibeCraft mob. */
public final class VCModelLayers {
	private VCModelLayers() {
	}

	public static LayerDefinition humanoid() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8, 8, 8),
				PartPose.ZERO);
		root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4.5f, -9.0f, -4.5f, 9, 9, 9),
				PartPose.ZERO);
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0f, 0.0f, -2.0f, 8, 12, 4),
				PartPose.ZERO);
		root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0f, -2.0f, -2.0f, 4, 12, 4),
				PartPose.offset(-5.0f, 2.0f, 0.0f));
		root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48).addBox(-1.0f, -2.0f, -2.0f, 4, 12, 4),
				PartPose.offset(5.0f, 2.0f, 0.0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0f, 0.0f, -2.0f, 4, 12, 4),
				PartPose.offset(-1.9f, 12.0f, 0.0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0f, 0.0f, -2.0f, 4, 12, 4),
				PartPose.offset(1.9f, 12.0f, 0.0f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Applies a simple walk cycle to the shared humanoid model. */
	public static void animate(HumanoidModel<?> model, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		model.head.yRot = netHeadYaw * ((float) Math.PI / 180f);
		model.head.xRot = headPitch * ((float) Math.PI / 180f);
		model.rightArm.xRot = (float) Math.cos(limbSwing * 0.6662f + (float) Math.PI) * 2.0f * limbSwingAmount * 0.5f;
		model.leftArm.xRot = (float) Math.cos(limbSwing * 0.6662f) * 2.0f * limbSwingAmount * 0.5f;
		model.rightLeg.xRot = (float) Math.cos(limbSwing * 0.6662f) * 1.4f * limbSwingAmount;
		model.leftLeg.xRot = (float) Math.cos(limbSwing * 0.6662f + (float) Math.PI) * 1.4f * limbSwingAmount;
	}

	/** Rebuilds a fresh model instance from a baked root. */
	public static HumanoidModel<?> bake(ModelPart root) {
		return new HumanoidModel<>(root);
	}
}