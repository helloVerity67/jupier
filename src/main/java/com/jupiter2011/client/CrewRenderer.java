package com.jupiter2011.client;

import com.jupiter2011.Jupiter2011Mod;
import com.jupiter2011.entity.CrewMemberEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Astronauts use the player model; the skin depends on the role. */
public class CrewRenderer extends BipedEntityRenderer<CrewMemberEntity, PlayerEntityModel<CrewMemberEntity>> {
    public CrewRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public Identifier getTexture(CrewMemberEntity e) {
        return Jupiter2011Mod.id("textures/entity/" + e.getRole().name().toLowerCase() + ".png");
    }

    @Override
    protected void scale(CrewMemberEntity e, MatrixStack matrices, float amount) {
        float s = e.getRole().scale;
        matrices.scale(s, 1.0f, s);
    }

    @Override
    public void render(CrewMemberEntity e, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vcp, int light) {
        if (e.isDeadPose()) {
            matrices.push();
            matrices.translate(0.0, 0.25, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90.0f));
            super.render(e, yaw, tickDelta, matrices, vcp, light);
            matrices.pop();
        } else {
            super.render(e, yaw, tickDelta, matrices, vcp, light);
        }
    }
}
