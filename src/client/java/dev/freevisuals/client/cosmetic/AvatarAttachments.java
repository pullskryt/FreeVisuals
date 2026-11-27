package dev.freevisuals.client.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Captures the actual posed model, including crouching, swimming and head rotation. */
public final class AvatarAttachments {
    public record Pose(Matrix4f head,Matrix4f body,Matrix4f leftLeg,Matrix4f rightLeg,float time,float movement){}
    private static Pose current;
    private static boolean worldPass;
    public static void beginFrame(){current=null;worldPass=true;}
    public static void endWorld(){worldPass=false;}
    public static boolean worldPass(){return worldPass;}
    public static Pose current(){return current;}
    public static boolean enabled(){var s=FreeVisualsClient.CONFIG;return s!=null&&(s.enabled("roosterHat")||s.enabled("chinaHat")||s.enabled("cosmeticWings")||s.enabled("cosmeticMantle")||s.enabled("cosmeticHeadpiece"));}
    public static void capture(LivingEntityRenderState state,PoseStack parent,PlayerModel model){
        if(current!=null||!worldPass||!enabled()||!(state instanceof AvatarRenderState avatar))return;
        var c=Minecraft.getInstance();if(c.player==null||avatar.id!=c.player.getId()||avatar.isInvisible||avatar.isSpectator||c.options.getCameraType().isFirstPerson())return;
        Matrix4f head=bone(parent.last().pose(),model.root(),model.head),body=bone(parent.last().pose(),model.root(),model.body);
        current=new Pose(head,body,bone(parent.last().pose(),model.root(),model.leftLeg),bone(parent.last().pose(),model.root(),model.rightLeg),avatar.ageInTicks/20f,avatar.walkAnimationSpeed);
    }
    public static Matrix4f bone(Matrix4fc parent,ModelPart root,ModelPart part){PoseStack stack=new PoseStack();stack.mulPose(new Matrix4f(parent));root.translateAndRotate(stack);part.translateAndRotate(stack);return new Matrix4f(stack.last().pose()).scale(1,-1,1);}
    private AvatarAttachments(){}
}
