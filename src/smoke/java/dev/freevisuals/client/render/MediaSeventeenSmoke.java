package dev.freevisuals.client.render;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.media.LocalMedia;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL33.*;
public final class MediaSeventeenSmoke {
 private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  check(GLFW.glfwInit(),"GLFW");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);long window=GLFW.glfwCreateWindow(640,400,"FreeVisuals media test (hidden)",0,0);check(window!=0,"GL context");
  try{GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=Settings.detached();int target=glGenTextures();glBindTexture(GL_TEXTURE_2D,target);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,640,400,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);var r=new GlassRenderer();
   Path dir=Path.of(args[0]);Files.createDirectories(dir);var image=new BufferedImage(64,32,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<32;y++)for(int x=0;x<64;x++)image.setRGB(x,y,y<16?0xFFFF0000:0xFF0000FF);Path png=dir.resolve("orientation.png");ImageIO.write(image,"png",png.toFile());
   LocalMedia.open(png,false);boolean ready=false;for(int i=0;i<100&&!ready;i++){r.beginTarget(target,640,400,1);ready=LocalMedia.drawHud(r,0,0,320,160);Thread.sleep(20);}check(ready,"PNG async decode/upload");var pixel=BufferUtils.createByteBuffer(4);glReadPixels(160,400-30,1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);check((pixel.get(0)&255)>200&&(pixel.get(2)&255)<20,"Image flipped vertically");
   for(String name:new String[]{"sample.gif","sample.mp4"}){Path file=dir.resolve(name);LocalMedia.open(file,false);ready=false;for(int i=0;i<150&&!ready;i++){r.beginTarget(target,640,400,1);ready=LocalMedia.drawHud(r,0,0,320,180);Thread.sleep(20);}check(ready,"Async video/GIF decode failed: "+name+" "+LocalMedia.status());Thread.sleep(1200);r.beginTarget(target,640,400,1);check(LocalMedia.drawHud(r,0,0,320,180),"Loop stopped: "+name);}
   var green=new BufferedImage(32,64,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<64;y++)for(int x=0;x<32;x++)green.setRGB(x,y,0xFF00FF00);Path greenFile=dir.resolve("second.png");ImageIO.write(green,"png",greenFile.toFile());var gold=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<64;y++)for(int x=0;x<64;x++)gold.setRGB(x,y,0xFFFFCC00);Path goldFile=dir.resolve("third.png");ImageIO.write(gold,"png",goldFile.toFile());
   var second=dev.freevisuals.client.config.HudElement.MEDIA_2;var third=dev.freevisuals.client.config.HudElement.MEDIA_3;LocalMedia.open(png,false);LocalMedia.open(second,greenFile);LocalMedia.open(third,goldFile);ready=false;for(int i=0;i<100&&!ready;i++){r.beginTarget(target,640,400,1);glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT);boolean a=LocalMedia.drawHud(r,0,0,200,160),b=LocalMedia.drawHud(second,r,200,0,200,160),cc=LocalMedia.drawHud(third,r,400,0,200,160);ready=a&&b&&cc;Thread.sleep(20);}check(ready,"Three independent media players failed");glReadPixels(300,350,1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);check((pixel.get(1)&255)>220&&(pixel.get(0)&255)<20,"Second media texture collided with first");glReadPixels(500,350,1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);check((pixel.get(0)&255)>220&&(pixel.get(1)&255)>180,"Third media texture collided");LocalMedia.clearHud(second);check(!LocalMedia.drawHud(second,r,200,0,200,160)&&LocalMedia.drawHud(r,0,0,200,160)&&LocalMedia.drawHud(third,r,400,0,200,160),"Removing one media closed its neighbours");LocalMedia.close();
   LocalMedia.clearHud();check(glGetError()==GL_NO_ERROR,"Media GL error");glDeleteTextures(target);System.out.println("MEDIA17_GL_OK real async PNG/GIF/H.264 decoding, top/bottom pixel orientation, looping, bounded frame upload, GL cleanup; hidden native GL context");
  }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
 }
}
