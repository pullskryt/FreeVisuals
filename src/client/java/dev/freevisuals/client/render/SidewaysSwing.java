package dev.freevisuals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class SidewaysSwing {
    public static void apply(PoseStack pose,float sign,float swing,double strength,double tempo,double angle){
        float t=(float)Math.pow(Math.clamp(swing,0,1),100/tempo);
        // The common sideways/block-hit silhouette is a guard held across the chest.
        // Visual reference: ReallyVisuals Custom Hand -> "Взмах", official overview at 3:04:
        // https://www.youtube.com/watch?v=xPKlJHypR7Y&t=184s . Independently recreated, no client code copied.
        // Its motion is a wrist arc; moving the entire item on Z produces a different stabbing animation.
        float pulse=(float)Math.sin(Math.sqrt(t)*Math.PI),amount=(float)strength/100;
        pose.translate(-sign*.14142136f,.08f,.14142136f);
        pose.mulPose(Axis.XP.rotationDegrees(-32*pulse*amount));
        pose.mulPose(Axis.YP.rotationDegrees(-sign*7*pulse*amount));
        // Use Minecraft's BLOCK item orientation so the item model stays broad-side visible.
        // The additional roll is centred on the existing 75° setting for old configs.
        pose.mulPose(Axis.XP.rotationDegrees(-102.25f));
        pose.mulPose(Axis.YP.rotationDegrees(sign*13.365f));
        pose.mulPose(Axis.ZP.rotationDegrees(sign*(78.05f+(float)angle-75)));
    }
    private SidewaysSwing(){}
}
