package dev.freevisuals.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.freevisuals.client.render.ArmorTransparency;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Armor transparency: swap the cutout armor sheet for a translucent one and scale the submitted color alpha. */
@Mixin(net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
    @WrapOperation(
        method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;")
    )
    private RenderType freevisuals$translucentSheet(Identifier texture,Operation<RenderType> original,
        EquipmentClientInfo.LayerType layerType,ResourceKey<EquipmentAsset> asset,Model<?> model,Object state,ItemStack stack,
        PoseStack pose,SubmitNodeCollector collector,int light,Identifier playerTexture,int order,int outlineColor){
        RenderType type=original.call(texture);
        float alpha=ArmorTransparency.alpha(layerType);
        return alpha>=1?type:ArmorTransparency.translucent(texture);
    }

    @WrapOperation(
        method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V")
    )
    private void freevisuals$alpha(OrderedSubmitNodeCollector collector,Model<?> model,Object state,PoseStack pose,RenderType type,
        int light,int overlay,int color,TextureAtlasSprite sprite,int outline,ModelFeatureRenderer.CrumblingOverlay crumbling,Operation<Void> original,
        EquipmentClientInfo.LayerType layerType,ResourceKey<EquipmentAsset> asset,Model<?> modelArg,Object stateArg,ItemStack stack,
        PoseStack poseArg,SubmitNodeCollector collectorArg,int lightArg,Identifier playerTexture,int order,int outlineColor){
        float alpha=ArmorTransparency.alpha(layerType);
        if(alpha<=0)return;
        if(alpha<1)color=ArmorTransparency.tint(color,alpha);
        original.call(collector,model,state,pose,type,light,overlay,color,sprite,outline,crumbling);
    }
}
