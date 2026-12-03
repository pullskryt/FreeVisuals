package dev.freevisuals.client.cosmetic;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.render.GlassRenderer;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;
public final class PetExpansionPreview {
 public static void main(String[] args)throws Exception{
  PetExpansionSmoke.verify();if(!GLFW.glfwInit())throw new AssertionError("GLFW");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
  int w=1440,h=1030;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals pets",0,0);
  try{GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=Settings.detached();
   int color=glGenTextures();glBindTexture(GL_TEXTURE_2D,color);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
   GlassRenderer r=new GlassRenderer();r.beginTarget(color,w,h,1);int depth=glGenTextures();glBindTexture(GL_TEXTURE_2D,depth);glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT32F,w,h,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);glDepthMask(true);glClearDepth(1);glClear(GL_DEPTH_BUFFER_BIT);r.solid(0,0,w,h,0,0xFF0C0D17);r.heading("FREEVISUALS / НОВЫЕ ПИТОМЦЫ",35,22,25,0xFFF2E9FF);r.text("Настоящие модели из игры · моргание, живые ушки и хвост · цвета настраиваются",35,59,13,0xFFB8ACC9);
   try(var renderer=new PetRenderer()){
    for(int row=0;row<2;row++)for(int col=0;col<3;col++){
     int x=30+col*470,y=102+row*445;r.beginTarget(color,w,h,1);r.solid(x,y,440,417,20,0xFF191824);r.text(new String[]{"Патрик · заяц","Ёжик","Собака"}[col]+(row==1?" · другой ракурс":""),x+20,y+18,18,0xFFEADFFA);
     glViewport(x+10,h-(y+390),420,340);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);glClear(GL_DEPTH_BUFFER_BIT);glDisable(GL_CULL_FACE);glEnable(GL_BLEND);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
     var matrix=new Matrix4f().ortho(-.65f,.65f,-.35f,.72f,-5,5).rotateX(.1f).rotateY(row==0?(float)Math.PI+.32f:.58f);
     int ink=row==0?0xC2B0E6:new int[]{0xF5E9D1,0xA97F60,0xCCA071}[col];var model=PetModels.make(col+3,ink,0xACDCCE,row==1?1:0);renderer.draw(model,matrix,col+3,row==0?.24f:.8f,1);
    }
   }
   r.beginTarget(color,w,h,1);r.text("Доступны в обычной и Legit-версии · ПКМ по Pet Companion → Питомец",35,1000,13,0xFFB8ACC9);glFinish();if(glGetError()!=GL_NO_ERROR)throw new AssertionError("Pet GL error");var pixels=BufferUtils.createByteBuffer(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,pixels);var result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=(y*w+x)*4;result.setRGB(x,h-y-1,0xFF000000|((pixels.get(i)&255)<<16)|((pixels.get(i+1)&255)<<8)|(pixels.get(i+2)&255));}Path target=Path.of(args[0]);Files.createDirectories(target.toAbsolutePath().getParent());ImageIO.write(result,"png",target.toFile());System.out.println("PET_PREVIEW_OK "+target);
  }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
 }
}
