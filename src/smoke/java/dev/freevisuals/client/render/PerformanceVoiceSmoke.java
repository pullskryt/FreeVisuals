package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.ui.VoiceChatSkin;
import de.maxhenkel.voicechat.gui.SkinFixtureScreen;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.nio.ByteBuffer;
import java.nio.file.*;
import static org.lwjgl.opengl.GL33.*;

/** Exercises the actual cropped compositor, shared glass backdrop and optional UI adapter. */
public final class PerformanceVoiceSmoke {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static void method(String owner,String name,String descriptor)throws Exception{
        try(var in=PerformanceVoiceSmoke.class.getResourceAsStream('/'+owner+".class")){check(in!=null,"Missing Minecraft class "+owner);var node=new ClassNode();new ClassReader(in).accept(node,0);check(node.methods.stream().anyMatch(m->m.name.equals(name)&&m.desc.equals(descriptor)),"Missing injection target "+name+descriptor);}
    }
    private static int texture(int w,int h,ByteBuffer data){int id=glGenTextures();glBindTexture(GL_TEXTURE_2D,id);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,data);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);return id;}
    private static ByteBuffer pixels(int texture,int w,int h){glBindTexture(GL_TEXTURE_2D,texture);ByteBuffer b=BufferUtils.createByteBuffer(w*h*4);glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,b);return b;}
    public static void main(String[] args)throws Exception{
        String gg="net/minecraft/client/gui/GuiGraphics",prefix="(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;";
        method(gg,"blit",prefix+"IIFFIIIIIII)V");method(gg,"blitSprite",prefix+"IIIII)V");method(gg,"blitSprite",prefix+"IIIIIIIII)V");method(gg,"drawString","(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V");
        method("net/minecraft/client/gui/screens/Screen","renderWithTooltipAndSubtitles","(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
        method("net/minecraft/client/gui/screens/Screen","renderTransparentBackground","(Lnet/minecraft/client/gui/GuiGraphics;)V");method("net/minecraft/client/gui/screens/Screen","renderBlurredBackground","(Lnet/minecraft/client/gui/GuiGraphics;)V");method("net/minecraft/client/gui/screens/Screen","renderPanorama","(Lnet/minecraft/client/gui/GuiGraphics;F)V");
        method("net/minecraft/client/gui/components/AbstractButton","renderDefaultSprite","(Lnet/minecraft/client/gui/GuiGraphics;)V");
        FreeVisualsClient.CONFIG=new Settings(Files.createTempDirectory(Path.of(args[0]),"perf-voice-config-"));
        check(!VoiceChatSkin.isVoiceScreen(null)&&!VoiceChatSkin.isVoiceScreen(new Object()),"Optional adapter claims unrelated screens");
        var screen=new SkinFixtureScreen();check(VoiceChatSkin.applies(screen),"Voice style default");check(VoiceChatSkin.bounds(screen).equals(new VoiceChatSkin.Bounds(90,60,248,219)),"Voice panel bounds changed the input coordinates");
        FreeVisualsClient.CONFIG.set("voiceChatStyle",0);check(!VoiceChatSkin.applies(screen),"Voice style cannot be switched off");FreeVisualsClient.CONFIG.set("voiceChatStyle",1);
        check(VoiceChatSkin.knownIcon("icons/microphone_button")&&!VoiceChatSkin.knownIcon("unrelated"),"Voice icon filter too broad");
        check(GLFW.glfwInit(),"GLFW failed");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        int width=640,height=480;long window=GLFW.glfwCreateWindow(width,height,"FreeVisuals performance regression (hidden)",0,0);check(window!=0,"No hidden context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();ByteBuffer gradient=BufferUtils.createByteBuffer(width*height*4);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++)gradient.put((byte)(x%125)).put((byte)(y%125)).put((byte)70).put((byte)128);gradient.flip();
            int source=texture(width,height,gradient),full=texture(width,height,null);GuiStyles.resolveRegion(source,full,width,height,0,0,width,height);ByteBuffer reference=pixels(full,width,height);
            for(float scale:new float[]{1,1.25f,1.6f,2,2.5f}){
                int x=Math.round(12*scale),y=Math.round(17*scale),w=Math.round(90*scale),h=Math.round(55*scale),cropped=texture(w,h,null);
                GuiStyles.resolveRegion(source,cropped,width,height,x,y,w,h);ByteBuffer result=pixels(cropped,w,h);
                for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++)for(int c=0;c<4;c++){int expected=reference.get(((y+yy)*width+x+xx)*4+c)&255,actual=result.get((yy*w+xx)*4+c)&255;check(Math.abs(actual-expected)<=1,"Cropped HUD drift/alpha/orientation at scale "+scale+" x="+xx+" y="+yy);}
                glDeleteTextures(cropped);
            }
            int a=texture(width,height,null),b=texture(width,height,null);GlassRenderer shared=new GlassRenderer(),second=new GlassRenderer();
            shared.beginTarget(a,width,height,1);shared.backdrop(14);shared.capture(12);glClearColor(0,0,0,0);glClear(GL_COLOR_BUFFER_BIT);shared.glass(35,40,220,90,18,.2f);ByteBuffer expected=pixels(a,width,height);
            second.beginTarget(b,width,height,1);glClearColor(0,0,0,0);glClear(GL_COLOR_BUFFER_BIT);check(second.useBackdrop(shared),"Matching shared backdrop rejected");second.glass(35,40,220,90,18,.2f);ByteBuffer actual=pixels(b,width,height);
            // The same capture must produce identical glass independently of the destination content.
            for(int yy=53;yy<115;yy++)for(int xx=50;xx<235;xx++)for(int c=0;c<3;c++){int p=((height-1-yy)*width+xx)*4+c;check(Math.abs((actual.get(p)&255)-(expected.get(p)&255))<=2,"Shared glass backdrop differs");}
            second.beginTarget(b,320,240,1);check(!second.useBackdrop(shared),"Backdrop from a different resolution reused");
            second.beginTarget(b,width,height,1);for(int i=0;i<5;i++)VoiceChatSkin.drawIcon(second,new String[]{"icons/microphone_button","icons/speaker_button","icons/hide_button","icons/record_button","icons/adjust_volumes"}[i],15+i*30,15,16,i%2==0,0xFFBD86FF);
            check(glGetError()==GL_NO_ERROR,"Compositor/voice icons generated OpenGL errors");System.out.println("PERFORMANCE_VOICE_SMOKE_OK assertions="+checks+"; cropped GUI matches full pass at five scales; shared glass, optional Voice Chat bounds and real Minecraft mixin targets passed");
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
