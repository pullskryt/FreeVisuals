package dev.freevisuals.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import dev.freevisuals.client.config.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
import java.util.*;

public final class AlphaTenSmoke {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static void near(float a,float b,String why){check(Math.abs(a-b)<.002f,why+" "+a+" / "+b);}
    public static final class Vertices implements VertexConsumer {
        public final List<float[]> vertices=new ArrayList<>();private float[] current;
        public VertexConsumer addVertex(float x,float y,float z){current=new float[]{x,y,z,0,0,255,255,255,255};vertices.add(current);return this;}
        public VertexConsumer setUv(float u,float v){current[3]=u;current[4]=v;return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){current[5]=r;current[6]=g;current[7]=b;current[8]=a;return this;}
        public VertexConsumer setColor(int c){return setColor(c>>16&255,c>>8&255,c&255,c>>>24);}
        public VertexConsumer setUv1(int x,int y){return this;}public VertexConsumer setUv2(int x,int y){return this;}public VertexConsumer setNormal(float x,float y,float z){return this;}public VertexConsumer setLineWidth(float width){return this;}
    }
    public static GuiElementRenderState quad(float x,float y,float w,float h,ScreenRectangle clip){return new GuiElementRenderState(){
        public RenderPipeline pipeline(){return null;}public TextureSetup textureSetup(){return null;}public ScreenRectangle scissorArea(){return clip;}public ScreenRectangle bounds(){return new ScreenRectangle((int)x,(int)y,(int)w,(int)h);}
        public void buildVertices(VertexConsumer out){out.addVertex(x,y,0).setUv(0,0).setColor(-1);out.addVertex(x,y+h,0).setUv(0,1).setColor(-1);out.addVertex(x+w,y+h,0).setUv(1,1).setColor(-1);out.addVertex(x+w,y,0).setUv(1,0).setColor(-1);}
    };}
    static void method(String owner,String name,String desc)throws Exception{try(var in=AlphaTenSmoke.class.getResourceAsStream("/"+owner+".class")){var node=new ClassNode();new ClassReader(in).accept(node,0);check(node.methods.stream().anyMatch(m->m.name.equals(name)&&m.desc.equals(desc)),"Missing native hook: "+owner+"."+name+desc);}}
    public static void main(String[] args)throws Exception{
        long ms=1_000_000;var latch=new TargetLatch<Object>();Object a=new Object(),b=new Object();
        latch.update(a,true,0);check(latch.held(0,750*ms),"Acquire");near(latch.opacity(500*ms,750*ms,375*ms),1,"Held at full opacity");
        latch.update(null,true,500*ms);check(latch.held(749*ms,750*ms),"Look-away loses target instantly");check(!latch.held(751*ms,750*ms),"Hold never expires");
        check(latch.opacity(900*ms,750*ms,375*ms)>0&&latch.opacity(900*ms,750*ms,375*ms)<1,"No target fade");check(latch.target(1126*ms,750*ms,375*ms)==null,"Expired target retained");
        float before=latch.opacity(950*ms,750*ms,375*ms);latch.update(a,true,950*ms);near(latch.opacity(950*ms,750*ms,375*ms),before,"Target reacquire jumps to full opacity");
        latch.update(a,true,1200*ms);check(latch.held(1300*ms,750*ms),"Reacquire");latch.update(null,false,1301*ms);check(latch.retained()==null,"Occluded/removed target retained");latch.update(b,true,1400*ms);check(latch.retained()==b,"New target delayed by old target");
        var motion=new HudVisibility();motion.update(true,0,380*ms,true);near(motion.alpha(0),0,"HUD appears instantly");near(motion.alpha(220*ms),1,"HUD fails to appear");motion.update(false,1000*ms,380*ms,true);near(motion.alpha(1000*ms),1,"Exit starts with a jump");float mid=motion.alpha(1150*ms);motion.update(true,1150*ms,380*ms,true);near(motion.alpha(1150*ms),mid,"Reappearance flickers");near(motion.alpha(1370*ms),1,"Reverse transition incomplete");
        motion.update(false,1500*ms,380*ms,false);check(!motion.active(1500*ms),"Animations-off ignores setting");
        var box=new ScreenRectangle(10,20,240,90);motion=new HudVisibility();motion.update(true,0,380*ms,true);motion.update(false,1000*ms,380*ms,true);
        for(int step=0;step<8;step++){
            var source=quad(10,20,240,90,new ScreenRectangle(22,25,205,70));var output=new Vertices();new HudGuiElement(source,box,motion,1000*ms+step*45*ms).buildVertices(output);
            check(!output.vertices.isEmpty()&&output.vertices.size()<1024,"Unbounded/empty shards");check(output.vertices.size()%4==0,"Invalid GUI quad packing");
            for(var v:output.vertices){for(float f:v)check(Float.isFinite(f),"NaN shard vertex");check(v[3]>=0&&v[3]<=1&&v[4]>=0&&v[4]<=1,"Corrupted texture coordinates");check(v[8]>=0&&v[8]<=255,"Invalid alpha");}
            if(step==0){double area=0;for(int i=0;i<output.vertices.size();i+=4){var p=output.vertices.get(i);var q=output.vertices.get(i+1);var r=output.vertices.get(i+2);area+=Math.abs((q[0]-p[0])*(r[1]-p[1])-(q[1]-p[1])*(r[0]-p[0]))*.5;}check(Math.abs(area-205*70)<.1,"Shards lose pixels or ignore the original skin clip: "+area);}
        }
        String gui="net/minecraft/client/gui/render/";method(gui+"GuiRenderer","addElementToMesh","(Lnet/minecraft/client/gui/render/state/GuiElementRenderState;)V");method(gui+"GuiRenderer","render","(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V");method(gui+"GuiRenderer","prepareText","()V");method(gui+"GuiRenderer","prepareItemElements","()V");
        method(gui+"state/GuiRenderState","submitGuiElement","(Lnet/minecraft/client/gui/render/state/GuiElementRenderState;)V");method(gui+"state/GuiRenderState","submitGlyphToCurrentLayer","(Lnet/minecraft/client/gui/render/state/GuiElementRenderState;)V");method(gui+"state/GuiRenderState","submitBlitToCurrentLayer","(Lnet/minecraft/client/gui/render/state/BlitRenderState;)V");method(gui+"state/GuiTextRenderState","ensurePrepared","()Lnet/minecraft/client/gui/Font$PreparedText;");method(gui+"state/GuiItemRenderState","itemStackRenderState","()Lnet/minecraft/client/renderer/item/TrackingItemStackRenderState;");
        var s=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha10-"));s.set("targetLinger",1250);s.set("targetFade",600);var loaded=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha10-copy-"));loaded.apply(ConfigKey.decode(ConfigKey.encode(s)));check(loaded.integer("targetLinger")==1250&&loaded.integer("targetFade")==600,"Target timing lost in share key");
        String own="Local_123",alias="Hidden";
        check(dev.freevisuals.client.NicknamePrivacy.replace("Other Local_123 MoreLocal_123",own,alias).equals("Other Hidden MoreLocal_123"),"Other player's name modified");
        var prefix=net.minecraft.network.chat.Component.literal("[VIP] ").withStyle(net.minecraft.ChatFormatting.GOLD);
        prefix.append(net.minecraft.network.chat.Component.literal("Local_").withStyle(net.minecraft.ChatFormatting.RED));prefix.append(net.minecraft.network.chat.Component.literal("123").withStyle(net.minecraft.ChatFormatting.RED));prefix.append(net.minecraft.network.chat.Component.literal(" suffix").withStyle(net.minecraft.ChatFormatting.ITALIC));
        var changed=dev.freevisuals.client.NicknamePrivacy.replace(prefix,own,alias);check(changed.getString().equals("[VIP] Hidden suffix"),"Server prefix/suffix lost");
        var styles=new java.util.HashMap<String,net.minecraft.network.chat.Style>();changed.visit((style,text)->{styles.put(text,style);return java.util.Optional.empty();},net.minecraft.network.chat.Style.EMPTY);
        check(styles.get("[VIP] ").getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(net.minecraft.ChatFormatting.GOLD)),"Rank color lost");check(styles.get("Hidden").getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(net.minecraft.ChatFormatting.RED)),"Nickname color lost");check(styles.get(" suffix").isItalic(),"Suffix formatting lost");
        var other=net.minecraft.network.chat.Component.literal("[ADMIN] OtherPlayer").withStyle(net.minecraft.ChatFormatting.AQUA);check(dev.freevisuals.client.NicknamePrivacy.replace(other,own,alias)==other,"Unrelated component copied or renamed");
        check(dev.freevisuals.client.NicknamePrivacy.replace("Streamer Local_123",own,"Streamer Local_123").equals("Streamer Local_123"),"Alias replaced recursively");
        net.minecraft.util.FormattedCharSequence sequence=sink->{String text="[VIP] Local_123";for(int i=0;i<text.length();i++)if(!sink.accept(i,i<6?net.minecraft.network.chat.Style.EMPTY.withBold(true):net.minecraft.network.chat.Style.EMPTY.withItalic(true),text.charAt(i)))return false;return true;};
        var sequenceChanged=dev.freevisuals.client.NicknamePrivacy.replace(sequence,own,alias);StringBuilder visible=new StringBuilder();boolean[] correct={true};sequenceChanged.accept((i,style,cp)->{visible.appendCodePoint(cp);if(i<6&&!style.isBold()||i>=6&&!style.isItalic())correct[0]=false;return true;});check(visible.toString().equals("[VIP] Hidden")&&correct[0],"Formatted GUI sequence lost prefix or styles");
        System.out.println("ALPHA10_SMOKE_OK assertions="+checks+"; shared target hold/fade/revoke/reacquire; reversible HUD opening; native shards conserve clipped area and UV; native method selectors; timing config");
    }
}
