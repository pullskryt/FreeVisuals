package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.cosmetic.*;
import dev.freevisuals.client.media.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL33.*;

/** Exercises real glyph/companion geometry offscreen; does not launch Minecraft or contact a player. */
public final class WorldMusicSmoke {
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    private static MusicService.Snapshot track(String key,long position,boolean playing,long now,Lyrics lyrics){return new MusicService.Snapshot(key,"Fixture","Fixture","Fixture",position,30000,true,playing,now,null,lyrics,"Local LRC");}
    public static void main(String[] args)throws Exception{
        long t=1_000_000_000L;Lyrics lyrics=Lyrics.parse("[00:01]Первая строка\n[00:04]Вторая строка\n[00:08]\n[00:10]После паузы");var captions=new WorldLyrics();
        check(!captions.sample(track("A",0,false,t,lyrics),t).visible(),"No lyric before first timestamp");
        var first=track("A",1200,false,t,lyrics);captions.sample(first,t);check(captions.sample(first,t+400_000_000).current().equals("Первая строка"),"Paused caption keeps its timeline position");
        var second=track("A",4200,false,t,lyrics);var f=captions.sample(second,t+500_000_000);check(f.current().equals("Вторая строка")&&f.outgoing().equals("Первая строка"),"Line transition includes outgoing caption");check(captions.sample(second,t+900_000_000).outgoing().isBlank(),"Outgoing caption expires");
        f=captions.sample(track("B",1200,false,t,lyrics),t+1_000_000_000);check(f.outgoing().isBlank(),"New song never shows previous song's lyrics");
        check(!captions.sample(MusicService.Snapshot.empty(""),t+2_000_000_000).visible(),"Unavailable player clears world caption");
        var seek=WorldLyrics.select(track("A",10500,false,t,lyrics),t);check(seek.text().equals("После паузы"),"Seek selects actual timed line");check(WorldLyrics.select(track("A",8500,false,t,lyrics),t).text().isBlank(),"Instrumental gap stays blank");
        Vec3 anchor=WorldMusicText.spawn(Vec3.ZERO,new org.joml.Quaternionf(),3,0,.5,.2);check(anchor.distanceTo(new Vec3(.5,.2,-3))<.00001,"Caption spawns once in front of the camera with a random offset");
        PetFollower low=new PetFollower(),high=new PetFollower();low.sample(Vec3.ZERO,t);high.sample(Vec3.ZERO,t);Vec3 target=new Vec3(1,1,1),a=Vec3.ZERO,b=Vec3.ZERO;for(int i=1;i<=30;i++)a=low.sample(target,t+Math.round(i*1e9/30));for(int i=1;i<=144;i++)b=high.sample(target,t+Math.round(i*1e9/144));check(a.distanceTo(b)<.00001,"Pet following depends on frame rate");check(low.sample(new Vec3(100,0,0),t+2_000_000_000).x==100,"Pet follows teleports");
        for(int type=0;type<2;type++)for(int face=0;face<5;face++){var model=PetModels.make(type,0xC2B0E6,0xC298FF,face);for(var mesh:java.util.List.of(model.body(),model.face())){check(mesh.vertices()<65532&&mesh.vertices()%3==0,"Pet mesh budget");for(float value:mesh.data())check(Float.isFinite(value),"Non-finite pet geometry");}}
        check(GLFW.glfwInit(),"GLFW failed");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
        int w=1440,h=880;long window=GLFW.glfwCreateWindow(w,h,"FreeVisuals world text and pets (hidden)",0,0);check(window!=0,"No hidden context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();FreeVisualsClient.CONFIG=new Settings(Files.createTempDirectory(Path.of(args[1]),"world-music-config-"));
            int color=glGenTextures();glBindTexture(GL_TEXTURE_2D,color);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            GlassRenderer r=new GlassRenderer();r.beginTarget(color,w,h,1);int depth=glGenTextures();glBindTexture(GL_TEXTURE_2D,depth);glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT32F,w,h,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);
            WorldTextRenderer text=new WorldTextRenderer();var line=text.label();var upcoming=text.label();Matrix4f textMatrix=new Matrix4f().perspective(1,w/(float)h,.05f,50).translate(0,0,-3);
            glViewport(0,0,w,h);glClearColor(0,0,0,1);glDepthMask(true);glClearDepth(1);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);glDisable(GL_CULL_FACE);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glEnable(GL_BLEND);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
            line.draw("Текст музыки / World lyrics",textMatrix,.5f,4,0xE8D5FF,1,.5f);glFinish();ByteBuffer pixels=BufferUtils.createByteBuffer(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,pixels);int lit=0;for(int i=0;i<w*h;i++)if((pixels.get(i*4)&255)>100)lit++;check(lit>1500&&lit<50000,"Glyph alpha mask missing or solid rectangles: "+lit);
            glClearDepth(0);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);line.draw("Текст музыки / World lyrics",textMatrix,.5f,4,0xE8D5FF,1,.5f);pixels.clear();glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,pixels);int occluded=0;for(int i=0;i<w*h;i++)if((pixels.get(i*4)&255)>100)occluded++;check(occluded==0,"World lyrics ignored scene depth");glClearDepth(1);glClear(GL_DEPTH_BUFFER_BIT);
            r.beginTarget(color,w,h,1);r.solid(0,0,w,h,0,0xFF090B12);r.heading("FREEVISUALS / COMPANIONS + WORLD LYRICS",44,26,25,0xFFF0E8FF);r.text("Настоящие модели и шрифт из мода · рендер без запуска Minecraft",45,65,12,0xFFAB9EBF);
            r.solid(25,99,w-50,295,20,0xFF111420);glViewport(25,h-394,w-50,295);glEnable(GL_DEPTH_TEST);glDepthMask(true);glDisable(GL_CULL_FACE);
            NativeMesh mesh=new NativeMesh();NativeMesh.Builder floor=new NativeMesh.Builder();for(int z=0;z<12;z++)for(int x=-8;x<8;x++)floor.quad(new Vector3f(x,-.6f,-z),new Vector3f(x+1,-.6f,-z),new Vector3f(x+1,-.6f,-z-1),new Vector3f(x,-.6f,-z-1),((x+z)&1)==0?0xFF1C2233:0xFF171D2D);Matrix4f projection=new Matrix4f().perspective(1,(w-50)/295f,.05f,50);mesh.draw(floor,projection,0);glDepthMask(false);
            line.draw("Свет за окном, и мы снова в пути",new Matrix4f(projection).translate(0,.03f,-3),.45f,5.2f,0xD4ACFF,1,.6f);upcoming.draw("Следующая строка — в игровом мире",new Matrix4f(projection).translate(0,-.27f,-3),.3f,5.2f,0xC5B9DA,.5f,.2f);
            for(int i=0;i<4;i++){
                int x=25+i*353;r.beginTarget(color,w,h,1);r.solid(x,417,332,385,19,0xFF111420);glViewport(x,h-766,332,330);glDepthMask(true);glEnable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);Matrix4f matrix=new Matrix4f().ortho(-.44f,.44f,-.36f,.51f,-5,5).rotateY((float)Math.PI+(i==0?.2f:0));var model=PetModels.make(i==0?0:1,i==0?0xC2B0E6:0xB8C6D6,0xC9A3FF,i==0?0:i-1);mesh.draw(model.body(),matrix,0);mesh.draw(model.face(),matrix,0);r.beginTarget(color,w,h,1);r.heading(new String[]{"Кубик-котик","Робот  >*<","Робот  :33","Робот  ^_^"}[i],x+20,765,19,0xFFE8DDF7);
            }
            r.beginTarget(color,w,h,1);r.text("Плавное следование · моргание котика · смена эмоций робота · свой цвет и размер",44,833,13,0xFFBEB0D3);glFinish();check(glGetError()==GL_NO_ERROR,"OpenGL error");pixels.clear();glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,pixels);BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int k=(y*w+x)*4;image.setRGB(x,h-y-1,0xFF000000|((pixels.get(k)&255)<<16)|((pixels.get(k+1)&255)<<8)|(pixels.get(k+2)&255));}ImageIO.write(image,"png",Path.of(args[0]).toFile());text.close();System.out.println("WORLD_MUSIC_SMOKE_OK lyric timing + pauses + track changes + depth + glyph alpha; pets + frame-rate independent follow; preview="+args[0]);
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
