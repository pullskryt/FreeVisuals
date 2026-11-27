package dev.freevisuals.client.render;

import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Tests real glass/text shaders at fractional UI scales without starting Minecraft. */
public final class GraphicsSmoke {
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        check(GLFW.glfwInit(),"GLFW initialization failed");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        dev.freevisuals.client.FreeVisualsClient.CONFIG=new dev.freevisuals.client.config.Settings(java.nio.file.Files.createTempDirectory(Path.of(args[0]),"graphics-config-"));
        int w=1600,h=1000;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals graphics regression (hidden)",0,0);check(window!=0,"No hidden OpenGL context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();GlassRenderer renderer=new GlassRenderer();int target=glGenTextures();
            ByteBuffer scene=BufferUtils.createByteBuffer(w*h*4);for(int y=0;y<h;y++)for(int x=0;x<w;x++){boolean sky=h-y<h*.43;int checker=((x/2+y/2)%2)*70;scene.put((byte)(sky?18:45+checker)).put((byte)(sky?20:80+checker)).put((byte)(sky?35:30+checker)).put((byte)255);}scene.flip();
            for(float scale:new float[]{1,1.25f,1.6f}){
                glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,target);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,scene);scene.rewind();glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
                glPixelStorei(GL_UNPACK_ROW_LENGTH,37);glPixelStorei(GL_UNPACK_SKIP_ROWS,3);glPixelStorei(GL_UNPACK_SKIP_PIXELS,2);
                renderer.beginTarget(target,w,h,scale);renderer.capture(14);float gw=w/scale,gh=h/scale;renderer.glass(18,14,gw-36,gh-28,24,0,.65f,0xbd86ff);
                renderer.text("FreeVisuals · Кириллица / Latin",40,29,26,0xFFF3E6FF);
                float py=83;for(float font:new float[]{9,10.5f,11,12}){renderer.text("Ватермарка · Кейбинды · Нажми клавишу · 00:24",40,py,font,0xFFF0E3FB);py+=24;}
                float bx=gw-216,by=75,bw=170,bh=44;renderer.glass(bx,by,bw,bh,22,.1f,.65f,0xbd86ff);renderer.centeredText("R SHIFT",bx,by,bw,bh,12,0xFFF8F0FF);
                renderer.glass(39,gh*.46f,gw*.45f,gh*.47f,24,0,.65f,0xbd86ff);renderer.glass(gw*.52f,gh*.46f,gw*.44f,gh*.47f,24,0,.65f,0xbd86ff);
                renderer.text("Мир и освещение",55,gh*.46f+17,13,0xFFF0E3FB);renderer.text("Кейбинды",gw*.52f+17,gh*.46f+17,13,0xFFF0E3FB);
                renderer.text("Плотное размытие без повторяющихся контуров",55,gh*.46f+46,9,0xFFF0E3FB);
                renderer.text("Меню FreeVisuals",gw*.52f+17,gh*.46f+52,11,0xFFF0E3FB);renderer.glass(gw-157,gh*.46f+43,105,32,16,0,.65f,0xbd86ff);renderer.centeredText("R SHIFT",gw-157,gh*.46f+43,105,32,10.5f,0xFFF8F0FF);
                int[] coverPixels=new int[64*64];for(int iy=0;iy<64;iy++)for(int ix=0;ix<64;ix++)coverPixels[iy*64+ix]=iy<32?0xffff4040:0xff4050ff;
                var cover=new dev.freevisuals.client.media.MusicService.Cover("graphics-cover",64,64,coverPixels);
                var lyrics=dev.freevisuals.client.media.Lyrics.parse("[00:00]Предыдущая строка\n[00:05]Текущая строка текста\n[00:10]Следующая строка");
                var track=new dev.freevisuals.client.media.MusicService.Snapshot("fixture","FreeVisuals · Media Session","Проверка обложки и текста","System Player",6500,180000,true,false,System.nanoTime(),cover,lyrics,"Local LRC");
                float musicX=gw-MusicHud.WIDTH-28,musicY=gh-MusicHud.HEIGHT-30;
                glPixelStorei(GL_UNPACK_ROW_LENGTH,97);glPixelStorei(GL_UNPACK_SKIP_ROWS,3);glPixelStorei(GL_UNPACK_SKIP_PIXELS,2);
                MusicHud.draw(renderer,track,musicX,musicY);
                glFinish();ByteBuffer read=BufferUtils.createByteBuffer(w*h*4);glPixelStorei(GL_PACK_ALIGNMENT,1);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,read);BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){int p=(y*w+x)*4;image.setRGB(x,h-y-1,0xff000000|((read.get(p)&255)<<16)|((read.get(p+1)&255)<<8)|(read.get(p+2)&255));}
                int topCover=image.getRGB(Math.round((musicX+35)*scale),Math.round((musicY+25)*scale)),bottomCover=image.getRGB(Math.round((musicX+35)*scale),Math.round((musicY+59)*scale));
                check(((topCover>>16)&255)>220&&(bottomCover&255)>220,"Album art upload/orientation failed at scale "+scale);
                check(glGetError()==GL_NO_ERROR,"OpenGL error after Music HUD at scale "+scale);
                int minX=w,minY=h,maxX=-1,maxY=-1;for(int y=(int)((by+5)*scale);y<(by+bh-5)*scale;y++)for(int x=(int)((bx+8)*scale);x<(bx+bw-8)*scale;x++){int c=image.getRGB(x,y);if(((c>>16)&255)>210&&((c>>8)&255)>200&&(c&255)>210){minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);}}
                check(maxX>minX&&maxY>minY,"Missing text at scale "+scale);double dx=(minX+maxX+1)/2.0-(bx+bw/2)*scale,dy=(minY+maxY+1)/2.0-(by+bh/2)*scale;check(Math.abs(dx)<2&&Math.abs(dy)<1.1,"Text center drift at scale "+scale+": "+dx+","+dy);
                double difference=0,mean=0;int count=0;for(int y=760;y<830;y++)for(int x=160;x<500;x++){int g=(image.getRGB(x,y)>>8)&255,g2=(image.getRGB(x+1,y)>>8)&255;difference+=Math.abs(g-g2);mean+=g;count++;}difference/=count;mean/=count;check(difference<3.5,"Blur retained pixel aliasing: "+difference);check(mean>65,"Glass lost framebuffer content: "+mean);
                Path output=Path.of(args[0],"freevisuals-render-"+Math.round(scale*100)+".png");ImageIO.write(image,"png",output.toFile());System.out.println("GRAPHICS_SCALE_OK scale="+scale+" center="+dx+","+dy+" pixelDelta="+difference+" background="+mean);
            }
            System.out.println("GRAPHICS_SMOKE_OK");
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
