package com.allclear.client;

import com.allclear.AllClear;
import com.allclear.StalkerEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

class AnnouncerRenderer extends MobRenderer<StalkerEntity, AnnouncerModel> {
    private static final ResourceLocation SKIN = new ResourceLocation(AllClear.ID, "textures/entity/announcer.png");
    private static final RenderType EYES = RenderType.eyes(new ResourceLocation(AllClear.ID, "textures/entity/announcer_eyes.png"));

    AnnouncerRenderer(EntityRendererProvider.Context context) {
        super(context, new AnnouncerModel(context.bakeLayer(AnnouncerModel.LAYER)), 0.4F);
        addLayer(new EyesLayer<StalkerEntity, AnnouncerModel>(this) {
            @Override
            public RenderType renderType() { return EYES; }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(StalkerEntity entity) { return SKIN; }
}
