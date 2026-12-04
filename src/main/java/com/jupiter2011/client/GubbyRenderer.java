package com.jupiter2011.client;

import com.jupiter2011.Jupiter2011Mod;
import com.jupiter2011.entity.GubbyEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class GubbyRenderer extends MobEntityRenderer<GubbyEntity, GubbyModel> {
    public GubbyRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new GubbyModel(ctx.getPart(Jupiter2011Client.GUBBY_LAYER)), 0.4f);
    }

    @Override
    public Identifier getTexture(GubbyEntity e) {
        return Jupiter2011Mod.id("textures/entity/gubby.png");
    }
}
