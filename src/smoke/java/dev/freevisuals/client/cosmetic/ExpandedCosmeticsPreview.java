package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.render.*;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Renders the actual cosmetic meshes in a hidden context; never starts Minecraft. */
public final class ExpandedCosmeticsPreview {
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    private static void validate(CosmeticModels.Model model,String name){for(var mesh:List.of(model.surface(),model.light())){check(mesh.vertices()<65532,name+" mesh budget");check(mesh.vertices()%3==0,name+" incomplete triangles");for(float v:mesh.data())check(Float.isFinite(v),name+" non-finite vertex");}System.out.println("MODEL_OK "+name+" vertices="+model.surface().vertices()+" light="+model.light().vertices());}
    public static void main(String[] args)throws Exception{
        ModelPart root=new ModelPart(List.of(),Map.of()),head=new ModelPart(List.of(),Map.of());Matrix4f parent=new Matrix4f().translate(0,1.5f,0).scale(1,-1,1);
        Vector3f seat=new Vector3f(0,.54f,0);Matrix4f straight=AvatarAttachments.bone(parent,root,head);Vector3f before=straight.transformPosition(new Vector3f(seat));head.xRot=.7f;head.yRot=.5f;
        Matrix4f turned=AvatarAttachments.bone(parent,root,head);Vector3f after=turned.transformPosition(new Vector3f(seat));check(before.distance(after)>.2f,"Hat seat still follows hitbox instead of head");check(turned.transformPosition(new Vector3f()).distance(straight.transformPosition(new Vector3f()))<.00001f,"Head rotation moved its pivot");head.y=4;Vector3f crouched=AvatarAttachments.bone(parent,root,head).transformPosition(new Vector3f());check(Math.abs(crouched.y-1.25f)<.00001,"Crouch translation ignored");System.out.println("HEAD_ATTACHMENT_OK pitch + yaw + crouching");
        int[] main={0xBFA0FF,0x83D2F7,0xD89BFF},second={0xF2EDFF,0xD5A6FF,0x282036};CosmeticModels.Model[] wing=new CosmeticModels.Model[3],ornament=new CosmeticModels.Model[3];
        for(int i=0;i<3;i++){wing[i]=CosmeticModels.wing(new int[]{3,4,0}[i],main[i],second[i]);ornament[i]=CosmeticModels.headpiece(new int[]{3,4,2}[i],i==1?0xE6D8C4:0xE9CFA9,main[i]);validate(wing[i],new String[]{"Prism","Lunar Moth","Seraph"}[i]);validate(ornament[i],new String[]{"Moon Diadem","Cat Ears","Petal Crown"}[i]);}
        for(int i=0;i<3;i++){var m=CosmeticModels.empty();CosmeticModels.mantle(m,i,0x181223,0xBFA0FF,1.25f,.4f,1);validate(m,i==0?"Velvet":i==1?"Split Silk":"Royal Pennant");}validate(CosmeticModels.hat(.65f,.32f,0xBD86FF,true),"China Hat");
        check(GLFW.glfwInit(),"GLFW failed");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        int w=1560,h=900;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals model preview (hidden)",0,0);check(window!=0,"No hidden context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=new Settings(Files.createTempDirectory(Path.of(args[1]),"cosmetics-config-"));FreeVisualsClient.CONFIG.set("uiStyle",1);
            int color=glGenTextures();glBindTexture(GL_TEXTURE_2D,color);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            GlassRenderer r=new GlassRenderer();r.beginTarget(color,w,h,1);r.solid(0,0,w,h,0,0xFF090B12);r.heading("FREEVISUALS  /  ATELIER",48,30,27,0xFFF5EFFF);r.text("Авторские модели · геометрия из мода · рендер без запуска игры",49,71,13,0xFFB9AFCB);
            int depth=glGenTextures();glBindTexture(GL_TEXTURE_2D,depth);glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT32F,w,h,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);glDepthMask(true);glClearBufferfv(GL_DEPTH,0,new float[]{1});
            NativeMesh bodyMesh=new NativeMesh(),surface=new NativeMesh(),light=new NativeMesh();NativeMesh.Builder mannequin=new NativeMesh.Builder();
            CosmeticModels.ellipsoid(mannequin,new Vector3f(0,.24f,0),new Vector3f(.24f,.27f,.22f),0x363641,20,28);CosmeticModels.ellipsoid(mannequin,new Vector3f(0,-.39f,0),new Vector3f(.23f,.4f,.15f),0x292A35,20,28);for(int sign:new int[]{-1,1})CosmeticModels.ellipsoid(mannequin,new Vector3f(sign*.12f,-1.1f,0),new Vector3f(.095f,.38f,.1f),0x20212C,16,20);
            for(int i=0;i<3;i++){
                int x=24+i*512;r.beginTarget(color,w,h,1);r.solid(x,112,488,707,24,0xFF10131D);r.solid(x,112,488,707,24,0x28B9A1D8,1);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);glDisable(GL_CULL_FACE);glViewport(x,117,488,664);
                Matrix4f pv=new Matrix4f().ortho(-2.08f,2.08f,-1.78f,1.55f,-10,10).rotateY(.14f);
                glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);bodyMesh.draw(mannequin,pv,0);glDepthMask(false);
                var cape=CosmeticModels.empty();CosmeticModels.mantle(cape,i==0?2:i==1?0:1,i==1?0x112D3E:i==2?0x291725:0x19152A,main[i],1.25f,.35f,1);surface.draw(cape.surface(),pv,0);
                for(int sign:new int[]{-1,1}){Matrix4f matrix=new Matrix4f(pv).translate(sign*.14f,-.2f,.225f).rotateY(sign*.18f).rotateZ(sign*.04f).scale(sign*.87f,.87f,.87f);surface.draw(wing[i].surface(),matrix,0);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);light.draw(wing[i].light(),matrix,0,.6f);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);}
                surface.draw(ornament[i].surface(),new Matrix4f(pv).translate(0,.06f,0),0);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);light.draw(ornament[i].light(),new Matrix4f(pv).translate(0,.06f,0),0,.45f);
            }
            r.beginTarget(color,w,h,1);for(int i=0;i<3;i++){int x=48+i*512;r.heading(new String[]{"PRISM","LUNAR MOTH","SERAPH"}[i],x,771,22,0xFFF2E8FF);r.text(new String[]{"Royal Pennant / Moon Diadem","Velvet / Cat Ears","Split Silk / Petal Crown"}[i],x,804,12,0xFFAFA3C3);}r.text("Плавные поверхности, собственные силуэты и материалы. Локальная косметика FreeVisuals.",48,857,13,0xFFBEB0D3);
            glFinish();check(glGetError()==GL_NO_ERROR,"OpenGL error");ByteBuffer pixels=BufferUtils.createByteBuffer(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,pixels);BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int k=(y*w+x)*4;image.setRGB(x,h-y-1,0xFF000000|((pixels.get(k)&255)<<16)|((pixels.get(k+1)&255)<<8)|(pixels.get(k+2)&255));}ImageIO.write(image,"png",Path.of(args[0]).toFile());System.out.println("COSMETICS_PREVIEW_OK "+args[0]);
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
