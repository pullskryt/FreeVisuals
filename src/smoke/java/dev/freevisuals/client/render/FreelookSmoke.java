package dev.freevisuals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.freevisuals.client.config.Settings;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.io.InputStream;
import java.nio.file.*;

/** Camera/input and actual target bytecode checks without starting Minecraft. */
public final class FreelookSmoke {
    private static int checks;
    private static void check(boolean condition,String label){checks++;if(!condition)throw new AssertionError(label);}
    private static void near(float a,float b,String label){check(Math.abs(a-b)<.0001f,label+": "+a+" != "+b);}
    private static ClassNode read(String name)throws Exception{try(InputStream in=FreelookSmoke.class.getResourceAsStream('/'+name+".class")){if(in==null)throw new AssertionError(name);var c=new ClassNode();new ClassReader(in).accept(c,0);return c;}}
    private static MethodNode method(String owner,String name,String desc)throws Exception{return read(owner).methods.stream().filter(m->m.name.equals(name)&&m.desc.equals(desc)).findFirst().orElseThrow(()->new AssertionError(owner+"."+name+desc));}
    private static int calls(MethodNode method,String owner,String name,String desc){int count=0;for(var instruction:method.instructions)if(instruction instanceof MethodInsnNode call&&call.owner.equals(owner)&&call.name.equals(name)&&call.desc.equals(desc))count++;return count;}
    public static void main(String[] args)throws Exception{
        var angles=new FreelookAngles();angles.begin(30,10,false);angles.turn(100,-40,100);near(angles.yaw(),45,"Independent camera yaw");near(angles.pitch(),4,"Independent camera pitch");
        angles.turn(0,10000,100);near(angles.pitch(),90,"Pitch ceiling");angles.turn(0,-20000,100);near(angles.pitch(),-90,"Pitch floor");
        angles.begin(170,20,true);near(angles.yaw(),-10,"Front view yaw");near(angles.pitch(),-20,"Front view pitch");
        angles.begin(0,0,false);angles.turn(2400,0,100);near(angles.yaw(),0,"Full orbit wraps cleanly");
        angles.turn(100,100,50);near(angles.yaw(),7.5f,"Sensitivity scaling");
        PoseStack first=new PoseStack(),last=new PoseStack();SidewaysSwing.apply(first,1,0,100,100,75);SidewaysSwing.apply(last,1,1,100,100,75);
        check(first.last().pose().equals(last.last().pose(),.00001f),"Sideways swing returns to its idle pose");
        float[] base=first.last().pose().get(new float[16]);
        for(int side:new int[]{-1,1})for(int i=0;i<=100;i++){var pose=new PoseStack();SidewaysSwing.apply(pose,side,i/100f,160,180,110);for(float f:pose.last().pose().get(new float[16]))check(Float.isFinite(f),"Finite swing transform");near(pose.last().pose().m30(),-side*.14142136f,"Wrist keeps its pivot");}
        for(int side:new int[]{-1,1}){
            PoseStack sword=new PoseStack();SidewaysSwing.apply(sword,side,0,100,100,75);
            sword.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90));sword.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(25));
            var blade=sword.last().pose().transformDirection(new org.joml.Vector3f(1,1,0)).normalize();var face=sword.last().pose().transformDirection(new org.joml.Vector3f(0,0,1)).normalize();
            if(side==1){check(blade.x<-.75f&&blade.y>.35f&&blade.y<.6f,"Block guard points the blade across the chest to the left");check(face.z>.9f,"Wide blade face is visible in the guard pose");}
        }
        PoseStack strike=new PoseStack();SidewaysSwing.apply(strike,1,.25f,100,100,75);near(strike.last().pose().m32(),first.last().pose().m32(),"Block-hit rotates at the wrist instead of translating the whole sword");
        var tip=new org.joml.Vector3f(-.815f,.491f,-.306f);var relative=new Matrix4f(strike.last().pose()).mul(new Matrix4f(first.last().pose()).invert());check(relative.transformPosition(new org.joml.Vector3f(tip)).z<tip.z-.15f,"Blade tip sweeps forward in an arc");
        var clear=ItemTint.sample(0,0,100);near(clear.red(),1,"Zero tint strength");near(clear.alpha(),1,"Opaque item");var tint=ItemTint.sample(0x804020,100,35);near(tint.red(),128/255f,"Tint red");near(tint.green(),64/255f,"Tint green");near(tint.blue(),32/255f,"Tint blue");near(tint.alpha(),.35f,"Tint alpha");near(ItemTint.sample(0xFFFFFF,100,0).alpha(),0,"Fully transparent item");
        var normal=new Matrix4f().perspective(1,16f/9,.05f,1000);var stretched=new Matrix4f().perspective(1,AspectRatio.ratio(0,2),.05f,1000);check(stretched.m00()>normal.m00(),"4:3 makes the scene wider");near(stretched.m11(),normal.m11(),"Vertical field of view unchanged");near(AspectRatio.ratio(4,1.55),1.55f,"Custom ratio");
        Settings settings=new Settings(Files.createTempDirectory(Path.of(args[0]),"freelook-config-"));check(settings.freelookKey==GLFW.GLFW_KEY_LEFT_ALT,"Default Left Alt");settings.freelookKey=GLFW.GLFW_KEY_B;settings.set("freelookSensitivity",135);settings.set("aspectCustom",1.55);var snapshot=settings.snapshot();var loaded=new Settings(Path.of(args[0]).resolve("unused-freelook"));loaded.apply(snapshot);check(loaded.freelookKey==GLFW.GLFW_KEY_B&&loaded.value("freelookSensitivity")==135,"Freelook settings survive presets");check(loaded.conflicts("zoom",GLFW.GLFW_KEY_B)&&!loaded.conflicts("freelook",GLFW.GLFW_KEY_B),"Freelook key conflict checks");
        var camera=method("net/minecraft/client/Camera","setup","(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;ZZF)V");check(calls(camera,"net/minecraft/client/Camera","setRotation","(FF)V")==4,"Camera rotation injection sites");
        var legacy=settings.snapshot();legacy.remove("freelookKey");var macros=new com.google.gson.JsonArray();var macro=new com.google.gson.JsonObject();macro.addProperty("id","legacy-alt");macro.addProperty("key",GLFW.GLFW_KEY_LEFT_ALT);macro.addProperty("message","/home");macros.add(macro);legacy.add("chatBinds",macros);loaded.apply(legacy);check(loaded.freelookKey==-1&&loaded.chatBinds.getFirst().key()==GLFW.GLFW_KEY_LEFT_ALT,"Upgrade preserves an existing Alt macro");
        var mouse=method("net/minecraft/client/MouseHandler","turnPlayer","(D)V");check(calls(mouse,"net/minecraft/client/player/LocalPlayer","turn","(DD)V")==1,"Mouse redirection site");
        var projection=method("net/minecraft/client/renderer/GameRenderer","getProjectionMatrix","(F)Lorg/joml/Matrix4f;");check(calls(projection,"org/joml/Matrix4f","perspective","(FFFF)Lorg/joml/Matrix4f;")==1,"Aspect ratio injection site");
        method("net/minecraft/client/renderer/GameRenderer","updateCamera","(Lnet/minecraft/client/DeltaTracker;)V");
        method("net/minecraft/client/renderer/ItemInHandRenderer","swingArm","(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V");
        var quads=method("net/minecraft/client/renderer/entity/ItemRenderer","renderQuadList","(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Ljava/util/List;[III)V");check(calls(quads,"com/mojang/blaze3d/vertex/VertexConsumer","putBulkData","(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFII)V")==1,"Item vertex color/alpha injection site");
        method("net/minecraft/client/renderer/entity/ItemRenderer","renderItem","(Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II[ILjava/util/List;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V");
        method("net/minecraft/client/gui/render/GuiRenderer","prepareItemElements","()V");method("net/minecraft/client/gui/render/GuiRenderer","invalidateItemAtlas","()V");
        for(var m:read("dev/freevisuals/client/Freelook").methods)for(var instruction:m.instructions)if(instruction instanceof MethodInsnNode call&&call.owner.startsWith("net/minecraft/"))check(!call.name.equals("setYRot")&&!call.name.equals("setXRot")&&!call.name.equals("turn"),"Freelook never steers the player");
        System.out.println("FREELOOK_SMOKE_OK assertions="+checks+"; camera orbit, short swing, tint alpha, aspect ratio, saved binding and Minecraft 1.21.11 targets");
    }
}
