package com.jupiter2011.client;

import com.jupiter2011.entity.GubbyEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/** Gubby: a round little blob. The face is painted on the front side of the body texture. */
public class GubbyModel extends EntityModel<GubbyEntity> {
    private final ModelPart root;

    public GubbyModel(ModelPart root) { this.root = root; }

    public static TexturedModelData getTexturedModelData() {
        ModelData md = new ModelData();
        ModelPartData r = md.getRoot();
        r.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-5f, -9f, -5f, 10f, 9f, 10f), ModelTransform.pivot(0f, 24f, 0f));
        r.addChild("foot_l", ModelPartBuilder.create().uv(0, 20).cuboid(-4f, 0f, -3f, 3f, 2f, 4f), ModelTransform.pivot(0f, 22f, 0f));
        r.addChild("foot_r", ModelPartBuilder.create().uv(0, 20).cuboid(1f, 0f, -3f, 3f, 2f, 4f), ModelTransform.pivot(0f, 22f, 0f));
        return TexturedModelData.of(md, 64, 32);
    }

    @Override
    public void setAngles(GubbyEntity e, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        root.getChild("body").pitch = MathHelper.sin(limbAngle * 0.8f) * 0.15f * limbDistance;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
