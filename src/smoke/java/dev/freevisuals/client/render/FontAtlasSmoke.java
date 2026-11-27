package dev.freevisuals.client.render;

import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Exercises the real font shader with Minecraft-like stale pixel-store state. */
public final class FontAtlasSmoke {
    public static void main(String[] args)throws Exception {
        if(!GLFW.glfwInit())throw new IllegalStateException("GLFW initialization failed");
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        int w=1000,h=360;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals font regression (hidden)",0,0);
        if(window==0)throw new IllegalStateException("Hidden OpenGL context creation failed");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();glViewport(0,0,w,h);
            glClearColor(.06f,.05f,.09f,1);glClear(GL_COLOR_BUFFER_BIT);
            glPixelStorei(GL_UNPACK_ROW_LENGTH,37);glPixelStorei(GL_UNPACK_SKIP_ROWS,3);glPixelStorei(GL_UNPACK_SKIP_PIXELS,2);
            GlassRenderer renderer=new GlassRenderer();renderer.initialize();
            for(String name:new String[]{"guiW","guiH"}){var f=GlassRenderer.class.getDeclaredField(name);f.setAccessible(true);f.setFloat(renderer,name.equals("guiW")?w:h);}
            var vao=GlassRenderer.class.getDeclaredField("vao");vao.setAccessible(true);glBindVertexArray(vao.getInt(renderer));
            glDisable(GL_DEPTH_TEST);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
            renderer.text("FreeVisuals",35,22,32,0xFFBD86FF);
            renderer.text("Визуальные эффекты",35,83,27,0xFFF0E5FB);
            renderer.text("Интерфейс / Кейбинды / Пресеты",35,140,23,0xFFF0E5FB);
            renderer.text("Fullbright    Time Changer    Motion Blur",35,195,18,0xFFD7C4E9);
            renderer.text("FreeVisuals  |  Fps 144  |  Ping 25  |  00:24",35,245,14,0xFFBD86FF);
            glFinish();ByteBuffer pixels=BufferUtils.createByteBuffer(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);int foreground=0;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=(y*w+x)*4,r=pixels.get(i)&255,g=pixels.get(i+1)&255,b=pixels.get(i+2)&255;image.setRGB(x,h-y-1,0xFF000000|(r<<16)|(g<<8)|b);if(r>90&&b>90)foreground++;}
            if(foreground<6000)throw new IllegalStateException("Font rendering incomplete: "+foreground+" foreground pixels");
            ImageIO.write(image,"png",Path.of(args[0]).toFile());System.out.println("FONT_ATLAS_SMOKE_OK foreground="+foreground+" GL="+glGetString(GL_VERSION));
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
