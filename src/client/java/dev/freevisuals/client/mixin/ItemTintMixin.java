package dev.freevisuals.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.freevisuals.client.render.ItemTint;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import java.util.List;

@Mixin(ItemRenderer.class)
public abstract class ItemTintMixin {
    @WrapMethod(method="renderItem")
    private static void freevisuals$tint(ItemDisplayContext context,PoseStack pose,MultiBufferSource buffers,int light,int overlay,int[] layers,List<BakedQuad> quads,RenderType type,ItemStackRenderState.FoilType foil,Operation<Void> original){
        var tint=ItemTint.forContext(context);var previous=ItemTint.CURRENT.get();
        if(tint==null)ItemTint.CURRENT.remove();else ItemTint.CURRENT.set(tint);
        try{
            if(tint!=null&&tint.alpha()<1){
                if(tint.alpha()<=0)return;
                // Keep the original atlas; an opaque block sheet otherwise discards vertex alpha.
                if(type==Sheets.solidBlockSheet()||type==Sheets.cutoutBlockSheet())type=Sheets.translucentBlockItemSheet();
                foil=ItemStackRenderState.FoilType.NONE;
            }
            original.call(context,pose,buffers,light,overlay,layers,quads,type,foil);
        }finally{if(previous==null)ItemTint.CURRENT.remove();else ItemTint.CURRENT.set(previous);}
    }
    @ModifyArgs(method="renderQuadList",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFII)V"))
    private static void freevisuals$vertexColor(Args args){
        var tint=ItemTint.CURRENT.get();if(tint==null)return;
        args.set(2,(Float)args.get(2)*tint.red());args.set(3,(Float)args.get(3)*tint.green());args.set(4,(Float)args.get(4)*tint.blue());args.set(5,(Float)args.get(5)*tint.alpha());
    }
}
