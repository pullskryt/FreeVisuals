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
    public record Remote(Pose pose,net.minecraft.client.player.AbstractClientPlayer owner,dev.freevisuals.client.config.Settings settings){}
    private static final java.util.List<Remote> remotes=new java.util.ArrayList<>();
    private static final AttachmentPassGate passes=new AttachmentPassGate();
    private static Pose current;
    private static boolean worldPass;
    public static void beginFrame(){current=null;remotes.clear();passes.beginFrame();worldPass=true;}
    public static void endWorld(){worldPass=false;}
    public static boolean worldPass(){return worldPass;}
    public static Pose current(){return current;}
    public static java.util.List<Remote> remotes(){return remotes;}
    public static boolean any(){return current!=null||!remotes.isEmpty();}
    public static boolean enabled(){var s=FreeVisualsClient.CONFIG;return s!=null&&(s.enabled("roosterHat")||s.enabled("chinaHat")||s.enabled("cosmeticWings")||s.enabled("cosmeticMantle")||s.enabled("cosmeticHeadpiece"));}
    public static void capture(LivingEntityRenderState state,PoseStack parent,PlayerModel model){
        if(!worldPass||dev.freevisuals.client.compat.ShaderCompatibility.shadowPass()||!(state instanceof AvatarRenderState avatar)||avatar.isInvisible||avatar.isSpectator||passes.captured(avatar.id))return;
        var c=Minecraft.getInstance();if(c.player==null||c.level==null||!(c.level.getEntity(avatar.id) instanceof net.minecraft.client.player.AbstractClientPlayer player))return;
        boolean self=player==c.player;var settings=self?dev.freevisuals.client.FreeVisualsClient.CONFIG:dev.freevisuals.client.online.OnlineCosmetics.profile(player.getUUID());
        if(settings==null||self&&(!enabled()||c.options.getCameraType().isFirstPerson()))return;
        if(!self&&(remotes.size()>=32||player.distanceToSqr(c.player)>Math.pow(dev.freevisuals.client.FreeVisualsClient.CONFIG.value("onlineRange"),2)))return;
        if(!passes.claim(avatar.id,dev.freevisuals.client.compat.ShaderCompatibility.shadowPass()))return;Matrix4f head=bone(parent.last().pose(),model.root(),model.head),body=bone(parent.last().pose(),model.root(),model.body);
        var pose=new Pose(head,body,bone(parent.last().pose(),model.root(),model.leftLeg),bone(parent.last().pose(),model.root(),model.rightLeg),avatar.ageInTicks/20f,avatar.walkAnimationSpeed);
        if(self)current=pose;else remotes.add(new Remote(pose,player,settings));
    }

    public static Matrix4f bone(Matrix4fc parent,ModelPart root,ModelPart part){PoseStack stack=new PoseStack();stack.mulPose(new Matrix4f(parent));root.translateAndRotate(stack);part.translateAndRotate(stack);return new Matrix4f(stack.last().pose()).scale(1,-1,1);}
    private AvatarAttachments(){}
}
