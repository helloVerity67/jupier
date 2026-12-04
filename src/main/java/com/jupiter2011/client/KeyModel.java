package com.jupiter2011.client;

import com.jupiter2011.entity.KeyEntity;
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

/** An upright key with a face on its ring. The boss variant also shows 8 tentacles. */
public class KeyModel extends EntityModel<KeyEntity> {
    private final ModelPart root;
    private final ModelPart[] tentacles = new ModelPart[8];

    public KeyModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 8; i++) tentacles[i] = root.getChild("tentacle" + i);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData md = new ModelData();
        ModelPartData r = md.getRoot();
        r.addChild("ring", ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -8f, -1f, 8f, 8f, 2f), ModelTransform.pivot(0f, 12f, 0f));
        r.addChild("shaft", ModelPartBuilder.create().uv(0, 12).cuboid(-1.5f, 0f, -1f, 3f, 12f, 2f), ModelTransform.pivot(0f, 12f, 0f));
        r.addChild("teeth1", ModelPartBuilder.create().uv(12, 12).cuboid(1.5f, 5f, -1f, 3f, 2f, 2f), ModelTransform.pivot(0f, 12f, 0f));
        r.addChild("teeth2", ModelPartBuilder.create().uv(12, 16).cuboid(1.5f, 9f, -1f, 2f, 2f, 2f), ModelTransform.pivot(0f, 12f, 0f));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            float px = (float) Math.cos(a) * 5f, py = 8f + (float) Math.sin(a) * 5f;
            r.addChild("tentacle" + i, ModelPartBuilder.create().uv(24, 12).cuboid(-1f, 0f, -1f, 2f, 10f, 2f),
                    ModelTransform.of(px, py, 0f, 0f, 0f, (float) (a + Math.PI / 2)));
        }
        return TexturedModelData.of(md, 64, 64);
    }

    @Override
    public void setAngles(KeyEntity e, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        root.roll = MathHelper.sin(limbAngle * 0.7f) * 0.25f * limbDistance + MathHelper.sin(animationProgress * 0.15f) * 0.04f;
        boolean boss = e.getTier() == KeyEntity.Tier.BOSS;
        for (int i = 0; i < 8; i++) {
            tentacles[i].visible = boss;
            tentacles[i].pitch = MathHelper.sin(animationProgress * 0.2f + i) * 0.3f;
        }
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
