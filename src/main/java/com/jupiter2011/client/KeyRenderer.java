package com.jupiter2011.client;

import com.jupiter2011.Jupiter2011Mod;
import com.jupiter2011.entity.KeyEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class KeyRenderer extends MobEntityRenderer<KeyEntity, KeyModel> {
    public KeyRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new KeyModel(ctx.getPart(Jupiter2011Client.KEY_LAYER)), 0.4f);
    }

    @Override
    public Identifier getTexture(KeyEntity e) {
        return Jupiter2011Mod.id("textures/entity/" + e.getTier().texture + ".png");
    }
}
