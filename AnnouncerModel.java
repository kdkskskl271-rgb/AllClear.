package com.allclear.client;

import com.allclear.AllClear;
import com.allclear.StalkerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Split head, a second face in the chest, floor-length arms and backwards knees. */
class AnnouncerModel extends HierarchicalModel<StalkerEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(AllClear.ID, "announcer"), "main");
    private final ModelPart root, leftHead, rightHead, leftArm, rightArm, leftLeg, rightLeg;

    AnnouncerModel(ModelPart root) {
        this.root = root;
        leftHead = root.getChild("left_head");
        rightHead = root.getChild("right_head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 32).addBox(-4, -16, -2, 8, 16, 4)
                .texOffs(48, 0).addBox(-5, -14, -3.5F, 10, 12, 3)
                .texOffs(32, 32).addBox(-1, -23, -1, 2, 8, 2), PartPose.ZERO);
        root.addOrReplaceChild("left_head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -11, -3.5F, 4, 11, 7),
                PartPose.offsetAndRotation(0, -21, 0, 0, 0, -0.3F));
        root.addOrReplaceChild("right_head", CubeListBuilder.create().texOffs(24, 0).addBox(0, -9, -3.5F, 4, 11, 7),
                PartPose.offsetAndRotation(0.5F, -22, 0, 0.15F, 0, 0.45F));
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "left" : "right";
            PartDefinition arm = root.addOrReplaceChild(name + "_arm", CubeListBuilder.create().texOffs(48, 32)
                    .addBox(-1, 0, -1, 2, 18, 2), PartPose.offsetAndRotation(side * 5, -15, 0, 0, 0, side * -0.18F));
            PartDefinition fore = arm.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(48, 32)
                    .addBox(-1, 0, -1, 2, 18, 2), PartPose.offsetAndRotation(0, 17, 0, -0.35F, 0, 0));
            for (int f = 0; f < 5; f++) {
                fore.addOrReplaceChild("finger" + f, CubeListBuilder.create().texOffs(60, 32).addBox(-0.5F, 0, -0.5F, 1, 8, 1),
                        PartPose.offsetAndRotation(0, 17, 0, (f % 2) * -0.4F, 0, (f - 2) * 0.28F));
            }
            PartDefinition leg = root.addOrReplaceChild(name + "_leg", CubeListBuilder.create().texOffs(68, 32)
                    .addBox(-1, 0, -1, 2, 13, 2), PartPose.offsetAndRotation(side * 2.5F, 0, 0, 0.45F, 0, 0));
            leg.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(68, 32).addBox(-1, 0, -1, 2, 13, 2),
                    PartPose.offsetAndRotation(0, 12.5F, 0, -0.9F, 0, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(StalkerEntity e, float swing, float amount, float age, float yaw, float pitch) {
        // Stutters in sharp steps instead of moving smoothly.
        float twitch = ((int) (age / 3) * 7919 % 11 == 0) ? 0.5F : 0F;
        leftHead.zRot = -0.3F - twitch;
        rightHead.zRot = 0.45F + Mth.sin(age * 0.07F) * 0.15F + twitch;
        rightHead.xRot = 0.15F + twitch;
        float step = Mth.cos(swing * 0.9F) * amount;
        leftLeg.xRot = 0.45F + step;
        rightLeg.xRot = 0.45F - step;
        float reach = e.mode() == StalkerEntity.HUNT ? -1.4F : 0F;
        leftArm.xRot = reach - step * 0.6F + twitch;
        rightArm.xRot = reach + step * 0.6F;
    }
}
