package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Local armor opacity for humanoid equipment; mesh, texture and data stay untouched. */
public final class ArmorTransparency {
    private static final Map<Identifier,RenderType> TRANSLUCENT=new ConcurrentHashMap<>();

    public static float alpha(EquipmentClientInfo.LayerType layerType){
        var config=FreeVisualsClient.CONFIG;
        if(config==null||!config.enabled("armorTransparency"))return 1;
        if(layerType!=EquipmentClientInfo.LayerType.HUMANOID&&layerType!=EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS)return 1;
        return (float)Math.clamp(config.value("armorOpacity")/100,0,1);
    }

    /** The armor cutout pipeline discards vertex alpha; the same texture on the translucent entity pipeline blends it. */
    public static RenderType translucent(Identifier texture){
        return TRANSLUCENT.computeIfAbsent(texture,id->RenderType.create("freevisuals_armor_translucent",
            RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT)
                .withTexture("Sampler0",id)
                .useLightmap()
                .useOverlay()
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                .affectsCrumbling()
                .sortOnUpload()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                .createRenderSetup()));
    }

    public static int tint(int color,float alpha){
        int applied=(int)Math.round(((color>>>24)&255)*alpha);
        return (applied<<24)|(color&0xFFFFFF);
    }
    private ArmorTransparency(){}
}
