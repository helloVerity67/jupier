package com.jupiter2011.client;

import com.jupiter2011.Jupiter2011Mod;
import com.jupiter2011.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public class Jupiter2011Client implements ClientModInitializer {
    public static final EntityModelLayer KEY_LAYER = new EntityModelLayer(Jupiter2011Mod.id("key"), "main");
    public static final EntityModelLayer GUBBY_LAYER = new EntityModelLayer(Jupiter2011Mod.id("gubby"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(KEY_LAYER, KeyModel::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(GUBBY_LAYER, GubbyModel::getTexturedModelData);
        EntityRendererRegistry.register(ModContent.CREW, CrewRenderer::new);
        EntityRendererRegistry.register(ModContent.KEY, KeyRenderer::new);
        EntityRendererRegistry.register(ModContent.GUBBY, GubbyRenderer::new);
    }
}
