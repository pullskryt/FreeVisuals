package dev.freevisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.ItemTags;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Unique private ItemStack freevisuals$item=ItemStack.EMPTY;
    @Inject(method="renderArmWithItem",at=@At("HEAD"))
    private void freevisuals$rememberItem(AbstractClientPlayer player,float partial,float pitch,InteractionHand hand,float swing,ItemStack item,float equip,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){freevisuals$item=item;}
    @Inject(method="swingArm",at=@At("HEAD"),cancellable=true)
    private void freevisuals$sideways(float swing,PoseStack pose,int side,HumanoidArm arm,CallbackInfo ci){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("swordSwing")||s.integer("swordStyle")!=5||!freevisuals$item.is(ItemTags.SWORDS))return;
        dev.freevisuals.client.render.SidewaysSwing.apply(pose,arm==HumanoidArm.RIGHT?1:-1,swing,s.value("swordStrength"),s.value("swordTempo"),s.value("sidewaysAngle"));ci.cancel();
    }
    @Inject(method="applyItemArmAttackTransform",at=@At("HEAD"),cancellable=true)
    private void freevisuals$sword(PoseStack pose,HumanoidArm arm,float swing,CallbackInfo ci){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("swordSwing")||!freevisuals$item.is(ItemTags.SWORDS))return;
        float t=(float)Math.pow(Math.clamp(swing,0,1),100/s.value("swordTempo")),a=(float)Math.sin(Math.sqrt(t)*Math.PI)*(float)s.value("swordStrength")/100,b=(float)Math.sin(t*Math.PI),sign=arm==HumanoidArm.RIGHT?1:-1;
        switch(s.integer("swordStyle")){
            case 0->{pose.mulPose(Axis.YP.rotationDegrees(sign*25*b));pose.mulPose(Axis.XP.rotationDegrees(-65*a));pose.mulPose(Axis.ZP.rotationDegrees(-sign*18*a));}
            case 1->{pose.mulPose(Axis.YP.rotationDegrees(sign*35*b));pose.mulPose(Axis.ZP.rotationDegrees(-sign*30*a));pose.mulPose(Axis.XP.rotationDegrees(-85*a));}
            case 2->{pose.mulPose(Axis.ZP.rotationDegrees(sign*360*t));pose.mulPose(Axis.XP.rotationDegrees(-35*a));}
            case 3->{pose.translate(sign*.2*b,0,0);pose.mulPose(Axis.YP.rotationDegrees(-sign*95*a));pose.mulPose(Axis.ZP.rotationDegrees(sign*30*b));}
            case 4->{pose.translate(0,0,-.6*b*(float)s.value("swordStrength")/100);pose.mulPose(Axis.XP.rotationDegrees(-45*a));}
        }
        ci.cancel();
    }
    @Inject(method="renderHandsWithItems",at=@At("HEAD"))
    private void freevisuals$scaleStart(float tick,PoseStack pose,SubmitNodeCollector collector,LocalPlayer player,int light,CallbackInfo ci){
        pose.pushPose();var config=FreeVisualsClient.CONFIG;if(config!=null&&config.enabled("customHand")){
            pose.translate(config.value("handX")/100,config.value("handY")/100,config.value("handZ")/100);
            pose.mulPose(Axis.XP.rotationDegrees((float)config.value("handPitch")));
            pose.mulPose(Axis.YP.rotationDegrees((float)config.value("handYaw")));
            pose.mulPose(Axis.ZP.rotationDegrees((float)config.value("handRoll")));
            float scale=(float)config.value("viewModel")/100;pose.scale(scale,scale,scale);
        }
    }
    @Inject(method="renderHandsWithItems",at=@At("RETURN"))
    private void freevisuals$scaleEnd(float tick,PoseStack pose,SubmitNodeCollector collector,LocalPlayer player,int light,CallbackInfo ci){pose.popPose();}
}
