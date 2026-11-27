package dev.freevisuals.client.cosmetic;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.render.*;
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
public final class AlphaSixPreview {
 private static void check(boolean pass,String why){if(!pass)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  check(GLFW.glfwInit(),"GLFW");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);int w=1440,h=680;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals actual model preview (hidden)",0,0);
  try{GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=new Settings(Files.createTempDirectory(Path.of(args[1]),"alpha6-"));
   int color=glGenTextures();glBindTexture(GL_TEXTURE_2D,color);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);GlassRenderer r=new GlassRenderer();r.beginTarget(color,w,h,1);r.solid(0,0,w,h,0,0xFF0C0B13);
   int depth=glGenTextures();glBindTexture(GL_TEXTURE_2D,depth);glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT32F,w,h,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);glDepthMask(true);glClearDepth(1);glClear(GL_DEPTH_BUFFER_BIT);
   r.heading("FREEVISUALS / COMPANIONS",34,24,24,0xFFF3E9FF);NativeMesh mesh=new NativeMesh();
   for(int i=0;i<4;i++){int x=24+i*354;r.beginTarget(color,w,h,1);r.solid(x,87,330,470,20,0xFF18131F);r.text(new String[]{"Котик","Робот","Призрак","Петушок · головной убор"}[i],x+20,581,17,0xFFEAD9FF);
    glViewport(x,180,330,330);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);glDisable(GL_CULL_FACE);Matrix4f matrix=new Matrix4f().ortho(-.5f,.5f,i==3?.25f:-.48f,i==3?1.25f:.52f,-4,4).rotateY((float)Math.PI+.28f);
    if(i<3){var m=PetModels.make(i,0xC2B0E6,0xBD86FF,0);for(var b:java.util.List.of(m.body(),m.face())){check(b.vertices()<65532,"mesh limit");float[] data=b.data();for(int j=0;j<data.length;j++){check(Float.isFinite(data[j]),"NaN");if(j%9==8)check(data[j]==1,"Body vertex has transparent alpha");}}mesh.draw(m.body(),matrix,0);mesh.draw(m.face(),matrix,0);}else{NativeMesh.Builder seat=new NativeMesh.Builder();PetModels.rounded(seat,new Vector3f(0,.34f,0),new Vector3f(.25f,.15f,.25f),.025f,0x4C405C);mesh.draw(seat,matrix,0);Rooster.render(matrix,0);}
   }
   r.beginTarget(color,w,h,1);r.text("Модели из мода · реальные материалы и запись глубины · без запуска Minecraft",34,635,12,0xFFBCA7CF);glFinish();ByteBuffer px=BufferUtils.createByteBuffer(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,px);BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int k=(y*w+x)*4;image.setRGB(x,h-y-1,0xFF000000|((px.get(k)&255)<<16)|((px.get(k+1)&255)<<8)|(px.get(k+2)&255));}ImageIO.write(image,"png",Path.of(args[0]).toFile());
   r.beginTarget(color,w,h,1);r.solid(0,0,w,h,0,0xFF102030);GlassShards.begin("test",true);r.solid(100,100,450,300,15,0xFFE0C0FA);GlassShards.finish("test",100,100,450,300,.42f);check(glGetError()==GL_NO_ERROR,"Shatter shader/GL error");GlassShards.finish("test",100,100,450,300,1);ByteBuffer point=BufferUtils.createByteBuffer(4);glReadPixels(300,h-250,1,1,GL_RGBA,GL_UNSIGNED_BYTE,point);check((point.get(0)&255)==16&&(point.get(1)&255)==32&&(point.get(2)&255)==48,"Shatter did not restore original parent");GlassShards.begin("test",false);
   r.beginTarget(color,w,h,1);r.solid(0,0,w,h,0,0xFFE0C0FA);GlassShards.snapshot("detached",100,100,450,300);r.solid(0,0,w,h,0,0xFF204830);GlassShards.finish("detached",100,100,450,300,.01f);glReadPixels(50,h-50,1,1,GL_RGBA,GL_UNSIGNED_BYTE,point);check((point.get(0)&255)==32&&(point.get(1)&255)==72,"Closing shards overwrote the live parent screen");GlassShards.finish("detached",100,100,450,300,1);glReadPixels(50,h-50,1,1,GL_RGBA,GL_UNSIGNED_BYTE,point);check((point.get(1)&255)==72,"Parent waits until shatter completion");GlassShards.begin("detached",false);check(glGetError()==GL_NO_ERROR,"Detached shard render error");System.out.println("ALPHA6_PREVIEW_OK opaque geometry, real glass shard shader, parent restoration; "+args[0]);
  }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
 }
}
