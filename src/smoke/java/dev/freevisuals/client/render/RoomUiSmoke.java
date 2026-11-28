package dev.freevisuals.client.render;
import dev.freevisuals.client.FreeVisualsClient;import dev.freevisuals.client.config.*;import dev.freevisuals.client.ui.GlassControl;
import org.lwjgl.glfw.GLFW;import org.lwjgl.opengl.GL;import org.lwjgl.BufferUtils;import java.awt.image.BufferedImage;import java.nio.ByteBuffer;import java.nio.file.Path;import javax.imageio.ImageIO;import java.util.*;import static org.lwjgl.opengl.GL33.*;
public final class RoomUiSmoke {
 public static void main(String[] args)throws Exception{
  net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();FreeVisualsClient.CONFIG=Settings.detached();FreeVisualsClient.CONFIG.set("animations",0);if(!GLFW.glfwInit())throw new AssertionError("GLFW");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);long window=GLFW.glfwCreateWindow(720,460,"FreeVisuals controls (hidden)",0,0);if(window==0)throw new AssertionError("GL context");
  try{GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();int texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,720,460,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
   var r=new GlassRenderer();r.beginTarget(texture,720,460,1);r.solid(0,0,720,460,0,0xFF171121);r.panel(24,24,420,378,24,.1f);r.heading("Комнаты",46,43,24,0xFFF3E8FC);r.text("Собственные кнопки и переключатели",47,82,11,0xFFC8B5DA);
   var button=new GlassControl(44,115,380,32,()->"Создать комнату",null,()->{});button.paint(r,100,130,0);
   var on=new GlassControl(44,160,380,32,()->"Голосовой канал",()->true,()->{});on.paint(r,0,0,0);
   new GlassControl(44,205,380,32,()->"ПвП в комнате",()->false,()->{}).paint(r,0,0,0);
   new GlassControl(44,250,380,32,()->"Микрофон: По умолчанию",null,()->{}).paint(r,0,0,0);
   new GlassControl(44,295,380,32,()->"Динамики: По умолчанию",null,()->{}).paint(r,0,0,0);
   new GlassControl(46,350,44,27,()->"◀",null,()->{}).paint(r,0,0,0);new GlassControl(100,350,44,27,()->"▶",null,()->{}).paint(r,0,0,0);
   var rows=List.of(new HudSystem.Row("Player One","11",true),new HudSystem.Row("Player Two","4",false));var data=new HudSystem.Data(HudElement.ROOM,258,84,rows);HudSystem.drawPlaced(r,new HudSystem.Placed(data,new HudPlacement.Rect(454,70,258,84),1));
   ByteBuffer pixels=BufferUtils.createByteBuffer(720*460*4);glReadPixels(0,0,720,460,GL_RGBA,GL_UNSIGNED_BYTE,pixels);BufferedImage img=new BufferedImage(720,460,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<460;y++)for(int x=0;x<720;x++){int i=((459-y)*720+x)*4;img.setRGB(x,y,((pixels.get(i+3)&255)<<24)|((pixels.get(i)&255)<<16)|((pixels.get(i+1)&255)<<8)|(pixels.get(i+2)&255));}ImageIO.write(img,"PNG",Path.of(args[0]).toFile());if(glGetError()!=GL_NO_ERROR)throw new AssertionError("GL rendering error");glDeleteTextures(texture);System.out.println("ROOM_UI_GL_OK custom controls, font and room status icons; Minecraft not started");
  }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
 }
}
