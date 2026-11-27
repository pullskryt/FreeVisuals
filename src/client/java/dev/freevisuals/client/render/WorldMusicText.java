package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.media.WorldLyrics;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import static org.lwjgl.opengl.GL33.*;

public final class WorldMusicText {
    private static final WorldLyrics LYRICS=new WorldLyrics();
    private static final WorldTextRenderer TEXT=new WorldTextRenderer();
    private static final WorldTextRenderer.Label current=TEXT.label();
    private static dev.freevisuals.client.media.WorldLyrics.Caption lastCaption;
    private static Vec3 fixedPosition;
    private static org.joml.Quaternionf fixedRotation;
    private static final java.util.Random RANDOM=new java.util.Random();
    private static WorldLyrics.Frame frame;
    public static void reset(){LYRICS.reset();frame=null;lastCaption=null;fixedPosition=null;fixedRotation=null;}
    public static boolean prepare(Minecraft c){
        var s=FreeVisualsClient.CONFIG;
        if(s==null||!s.enabled("worldMusicText")||c.level==null||c.player==null||FreeVisualsClient.MUSIC==null){reset();return false;}
        long now=System.nanoTime();var track=FreeVisualsClient.MUSIC.snapshot();frame=LYRICS.sample(track,now);var caption=WorldLyrics.select(track,now);
        if(caption.text().isBlank()){lastCaption=caption;fixedPosition=null;return false;}
        if(lastCaption==null||!caption.track().equals(lastCaption.track())||caption.index()!=lastCaption.index()||!caption.text().equals(lastCaption.text())){
            var camera=c.gameRenderer.getMainCamera();fixedRotation=new org.joml.Quaternionf(camera.rotation());
            fixedPosition=spawn(camera.position(),fixedRotation,(float)s.value("worldMusicDistance"),(float)s.value("worldMusicVertical")/100,RANDOM.nextDouble()*1.6-.8,RANDOM.nextDouble()*.55-.25);
            var hit=c.level.clip(new net.minecraft.world.level.ClipContext(camera.position(),fixedPosition,net.minecraft.world.level.ClipContext.Block.VISUAL,net.minecraft.world.level.ClipContext.Fluid.NONE,c.player));
            if(hit.getType()!=net.minecraft.world.phys.HitResult.Type.MISS){Vec3 delta=fixedPosition.subtract(camera.position());double distance=Math.max(.5,camera.position().distanceTo(hit.getLocation())-.2);fixedPosition=camera.position().add(delta.normalize().scale(distance));}
            lastCaption=caption;
        }
        return fixedPosition!=null;
    }
    public static Vec3 spawn(Vec3 camera,org.joml.Quaternionf rotation,float distance,float height,double jitterX,double jitterY){var offset=new org.joml.Vector3f((float)jitterX,height+(float)jitterY,-distance).rotate(rotation);return camera.add(offset.x,offset.y,offset.z);}
    public static void render(Matrix4fc projection,Matrix4fc view){
        var c=Minecraft.getInstance();if(frame==null||fixedPosition==null||c.player==null)return;var s=FreeVisualsClient.CONFIG;
        Vec3 location=fixedPosition,camera=c.gameRenderer.getMainCamera().position();
        if(location.distanceToSqr(camera)>4096)return;
        Matrix4f matrix=new Matrix4f(projection).mul(view).translate((float)(location.x-camera.x),(float)(location.y-camera.y),(float)(location.z-camera.z)).rotate(fixedRotation);
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(false);glDisable(GL_CULL_FACE);glEnable(GL_BLEND);glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        float height=(float)s.value("worldMusicSize")*.0032f,width=(float)s.value("worldMusicWidth")/100,alpha=(float)s.value("worldMusicOpacity")/100,glow=(float)s.value("worldMusicGlow")/100,t=frame.progress();
        int rgb=s.enabled("worldMusicAccent")?s.accent():s.integer("worldMusicColor");
        current.draw(frame.current(),new Matrix4f(matrix).translate(0,-height*.2f*(1-t),0),height,width,rgb,alpha*t,glow);
    }
    private WorldMusicText(){}
}
