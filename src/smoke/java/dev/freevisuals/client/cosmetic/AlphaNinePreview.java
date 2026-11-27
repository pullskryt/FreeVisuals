package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.render.*;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.cosmetic.PetModels;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.nio.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Real mesh/shader/depth preview in a hidden window, never starts Minecraft. */
public final class AlphaNinePreview {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        check(GLFW.glfwInit(),"GLFW init");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        int w=1600,h=760;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals Target ESP hidden preview",0,0);check(window!=0,"Hidden context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=new Settings(Files.createTempDirectory(Path.of(args[1]),"alpha9-preview-"));
            int texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            GlassRenderer r=new GlassRenderer();r.beginTarget(texture,w,h,1);r.solid(0,0,w,h,0,0xFF0E0B15);
            int depth=glGenTextures();glBindTexture(GL_TEXTURE_2D,depth);glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT32F,w,h,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"Framebuffer");
            r.heading("FREEVISUALS / TARGET ESP",32,24,27,0xFFF3E5FF);r.text("Один видимый игрок · 3D-эффекты · глубина сцены сохраняется",33,65,13,0xFFBFA8D9);
            var mesh=new NativeMesh();int total=0;
            for(int panel=0;panel<4;panel++){
                int x=24+panel*394;r.beginTarget(texture,w,h,1);r.solid(x,112,370,550,20,0xFF191320);r.text(new String[]{"Нити","Большие кристаллы","Маленькие кристаллы","Чёрная дыра"}[panel],x+18,129,17,0xFFEEDFFF);
                glViewport(x+5,145,360,430);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);glClear(GL_DEPTH_BUFFER_BIT);glDisable(GL_CULL_FACE);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
                var matrix=new Matrix4f().ortho(-1.6f,1.6f,-.95f,2.85f,.1f,20);
                var background=new NativeMesh.Builder();background.quad(new Vector3f(-2,-1,-6),new Vector3f(2,-1,-6),new Vector3f(2,3,-6),new Vector3f(-2,3,-6),0xFF292132);
                for(int k=-5;k<6;k++){background.line(new Vector3f(k*.4f,-.3f,-5.9f),new Vector3f(k*.4f,2.3f,-5.9f),.007f,0xFF3B2E48);background.line(new Vector3f(-2,k*.3f,-5.9f),new Vector3f(2,k*.3f,-5.9f),.007f,0xFF3B2E48);}mesh.draw(background,matrix,0);
                var body=new NativeMesh.Builder();PetModels.rounded(body,new Vector3f(0,1.58f,-4),new Vector3f(.25f,.25f,.25f),.035f,0xB9A3C6);PetModels.rounded(body,new Vector3f(0,1.02f,-4),new Vector3f(.25f,.31f,.13f),.025f,0x635277);
                for(int side:new int[]{-1,1}){PetModels.rounded(body,new Vector3f(side*.35f,1.0f,-4),new Vector3f(.095f,.3f,.1f),.025f,0x887296);PetModels.rounded(body,new Vector3f(side*.13f,.42f,-4),new Vector3f(.11f,.29f,.12f),.025f,0x463A54);}mesh.draw(body,matrix,0);
                var glow=new NativeMesh.Builder();var core=new NativeMesh.Builder();int style=panel==0?0:panel==3?2:1,small=panel==2?1:0;
                TargetEspGeometry.build(glow,core,new Vector3f(0,.95f,-4),new Vector3f(1,0,0),new Vector3f(0,1,0),new Vector3f(0,0,-1),.6f,1.8f,2.4,new TargetEspGeometry.Parameters(style,small,0xBD86FF,1,.92f,1,16));total+=glow.vertices()+core.vertices();
                glDepthMask(false);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);mesh.draw(core,matrix,0);glBlendFunc(GL_SRC_ALPHA,GL_ONE);mesh.draw(glow,matrix,0);
                check(glGetError()==GL_NO_ERROR,"Real effect shader/mesh error");
                if(panel==3){ByteBuffer pixel=BufferUtils.createByteBuffer(4);glReadPixels(x+185,145+(int)((1.02f+.95f)/3.8f*430),1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);check((pixel.get(0)&255)>50,"Black hole covers the model instead of staying behind it");}
            }
            r.beginTarget(texture,w,h,1);r.text("Реальная геометрия мода / нейтральный макет игрока / без запуска Minecraft",32,706,12,0xFFBDA4D2);glFinish();ByteBuffer bytes=BufferUtils.createByteBuffer(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,bytes);BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=(y*w+x)*4;image.setRGB(x,h-y-1,0xFF000000|((bytes.get(i)&255)<<16)|((bytes.get(i+1)&255)<<8)|(bytes.get(i+2)&255));}ImageIO.write(image,"png",Path.of(args[0]).toFile());
            System.out.println("ALPHA9_PREVIEW_OK real shaders and depth-tested dark core; vertices="+total+"; "+args[0]);
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
