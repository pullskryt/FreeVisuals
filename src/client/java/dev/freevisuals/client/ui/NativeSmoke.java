package dev.freevisuals.client.ui;

import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Explicit opt-in developer capture, never active in ordinary game launches. */
public final class NativeSmoke {
    public static void captureAndStop(Minecraft client){
        try{int w=client.getMainRenderTarget().width,h=client.getMainRenderTarget().height;ByteBuffer data=BufferUtils.createByteBuffer(w*h*4);int alignment=glGetInteger(GL_PACK_ALIGNMENT);glPixelStorei(GL_PACK_ALIGNMENT,1);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,data);glPixelStorei(GL_PACK_ALIGNMENT,alignment);BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=(y*w+x)*4;image.setRGB(x,h-y-1,0xFF000000|((data.get(i)&255)<<16)|((data.get(i+1)&255)<<8)|(data.get(i+2)&255));}ImageIO.write(image,"png",Path.of(System.getProperty("freevisuals.test.capture")).toFile());dev.freevisuals.client.FreeVisualsClient.LOG.info("FREEVISUALS_NATIVE_SMOKE_OK {}x{}",w,h);}catch(Exception e){dev.freevisuals.client.FreeVisualsClient.LOG.error("Native capture failed",e);}if(Boolean.getBoolean("freevisuals.test.stop"))client.execute(client::stop);
    }
    private NativeSmoke(){}
}
