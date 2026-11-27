package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.cosmetic.*;
import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.io.InputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Real shaders/font/layout and limb collision checks; never launches Minecraft or Discord. */
public final class AlphaMenuSmoke {
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    private static ClassNode read(String name)throws Exception{try(InputStream in=AlphaMenuSmoke.class.getResourceAsStream('/'+name+".class")){if(in==null)throw new AssertionError(name);var node=new ClassNode();new ClassReader(in).accept(node,0);return node;}}
    private static void method(String owner,String name,String desc)throws Exception{check(read(owner).methods.stream().anyMatch(m->m.name.equals(name)&&m.desc.equals(desc)),owner+'.'+name+desc);}
    public static void main(String[] args)throws Exception{
        method("net/minecraft/client/Minecraft","setScreen","(Lnet/minecraft/client/gui/screens/Screen;)V");
        method("net/minecraft/client/gui/screens/Screen","renderBackground","(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
        method("net/minecraft/client/gui/components/AbstractButton","renderWidget","(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
        method("net/minecraft/client/gui/components/AbstractSliderButton","renderWidget","(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
        method("net/minecraft/client/gui/components/AbstractSelectionList","renderSelection","(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;I)V");
        method("net/minecraft/client/gui/screens/LoadingOverlay","render","(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");method("net/minecraft/client/gui/screens/LoadingOverlay","tick","()V");
        method("net/minecraft/client/gui/screens/LevelLoadingScreen","render","(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
        check(read("net/minecraft/client/gui/screens/LoadingOverlay").fields.stream().anyMatch(f->f.name.equals("reload")),"Reload lifecycle field");
        var identity=new Matrix4f();var left=new Matrix4f().translate(.125f,-.75f,0).rotateX(-.7f);var right=new Matrix4f().translate(-.125f,-.75f,0).rotateX(.7f);
        var collision=new MantleCollision(identity,left,right);Vector3f ankle=left.transformPosition(new Vector3f(0,-.6f,0));var cloth=new Vector3f(ankle.x,ankle.y,.205f);collision.push(cloth);check(cloth.z>ankle.z+.1,"Rear leg pushes cloth backwards");Vector3f shoulder=new Vector3f(0,0,.205f);collision.push(shoulder);check(Math.abs(shoulder.z-.205f)<.00001,"Cloth attachment moved with the leg");
        var still=CosmeticModels.empty();var windy=CosmeticModels.empty();CosmeticModels.mantle(still,0,0x181223,0xBD86FF,1,0,1);CosmeticModels.mantle(windy,0,0x181223,0xBD86FF,1,0,1,collision,new CosmeticWind.Frame(.3f,.12f,.05f));check(!java.util.Arrays.equals(still.surface().data(),windy.surface().data()),"Wind/collision did not deform mantle");for(float value:windy.surface().data())check(Float.isFinite(value),"Non-finite cloth geometry");
        CosmeticWind wind=new CosmeticWind();long start=1_000_000_000;wind.sample(Vec3.ZERO,0,start);CosmeticWind.Frame motion=null;for(int i=1;i<=120;i++)motion=wind.sample(new Vec3(0,0,i*5/60.0),0,start+i*1_000_000_000L/60);check(motion.back()>.28&&motion.back()<.4,"Running wind strength");for(int i=121;i<=300;i++)motion=wind.sample(new Vec3(0,0,10),0,start+i*1_000_000_000L/60);check(Math.abs(motion.back())<.005,"Wind does not settle after stopping");
        var icon=ImageIO.read(AlphaMenuSmoke.class.getResourceAsStream("/assets/freevisuals/icon.png"));check(icon.getWidth()==256&&icon.getHeight()==256,"Fabric icon missing");
        check(GLFW.glfwInit(),"GLFW failed");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        int width=1440,height=900;long window=GLFW.glfwCreateWindow(width,height,"FreeVisuals alpha menu preview (hidden)",0,0);check(window!=0,"No hidden context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=new Settings(Files.createTempDirectory(Path.of(args[1]),"alpha-menu-config-"));
            int texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            GlassRenderer r=new GlassRenderer();r.beginTarget(texture,width,height,2.5f);r.backdrop(14);r.capture(16);float w=width/2.5f,h=height/2.5f;MenuSkin.title(r,w,h,2,1,"Player");
            String[] labels={"Одиночная игра","Мультиплеер","Настройки","Аккаунты","FreeVisuals","Discord"};float x=w/2-154,y=h*.5f;
            for(int i=0;i<labels.length;i++){float xx=x+i%2*157,yy=y+(i/2)*29;r.glass(xx,yy,151,24,10,i==0?.3f:0);r.centeredText(labels[i],xx+4,yy,143,24,8,0xFFF2E8FB);}
            r.glass(w/2-50,h-32,100,24,10,0);r.centeredText("Выйти из игры",w/2-50,h-32,100,24,8,0xFFF2E8FB);
            glFinish();check(glGetError()==GL_NO_ERROR,"Menu shader failed");ByteBuffer pixels=BufferUtils.createByteBuffer(width*height*4);glReadPixels(0,0,width,height,GL_RGBA,GL_UNSIGNED_BYTE,pixels);BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);for(int yy=0;yy<height;yy++)for(int xx=0;xx<width;xx++){int k=(yy*width+xx)*4;image.setRGB(xx,height-yy-1,0xFF000000|((pixels.get(k)&255)<<16)|((pixels.get(k+1)&255)<<8)|(pixels.get(k+2)&255));}ImageIO.write(image,"png",Path.of(args[0]).toFile());System.out.println("ALPHA_MENU_SMOKE_OK menus + real loading lifecycle selectors + icon + run wind + posed leg cloth collision; preview="+args[0]);
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
