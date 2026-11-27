package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import static org.lwjgl.opengl.GL33.*;

public final class TargetEsp {
    private static final NativeMesh mesh=new NativeMesh();
    private static final NativeMesh.Builder glow=new NativeMesh.Builder(),core=new NativeMesh.Builder();
    private static AbstractClientPlayer target;
    private static long acquired;
    public static boolean prepare(Minecraft c){
        var s=FreeVisualsClient.CONFIG;
        var found=s!=null&&s.enabled("targetEsp")&&s.enabled("targetHud")&&c.screen==null&&!c.options.hideGui&&c.player!=null?TargetHud.pick(c):null;
        if(found!=target){target=found;acquired=System.nanoTime();}
        return target!=null;
    }
    public static void render(Matrix4fc projection,Matrix4fc view){
        if(target==null||!target.isAlive())return;
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;
        // Recheck scene visibility immediately before the pass: no retained hidden target.
        if(TargetHud.pick(c)!=target){target=null;return;}
        float partial=c.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var position=target.getPosition(partial).add(0,target.getBbHeight()*.52,0);
        var camera=c.gameRenderer.getMainCamera();var relative=position.subtract(camera.position());
        Vector3f center=new Vector3f((float)relative.x,(float)relative.y,(float)relative.z),away=new Vector3f(center).normalize();
        if(!Float.isFinite(away.x))away.set(camera.forwardVector());
        Vector3f right=new Vector3f(1,0,0).rotate(camera.rotation()),up=new Vector3f(0,1,0).rotate(camera.rotation());
        long now=System.nanoTime();float enter=s.enabled("animations")?Math.clamp((now-acquired)/220_000_000f,0,1):1;
        var parameters=new TargetEspGeometry.Parameters(s.integer("targetEspStyle"),s.integer("targetEspCrystals"),s.enabled("targetEspAccent")?s.accent():s.integer("targetEspColor"),(float)s.value("targetEspSize")/100,(float)s.value("targetEspOpacity")/100*enter,(float)s.value("targetEspSpeed")/100,s.integer("targetEspThreads"));
        glow.clear();core.clear();TargetEspGeometry.build(glow,core,center,right,up,away,target.getBbWidth(),target.getBbHeight(),now/1e9,parameters);
        try(var saved=new GlassRenderer.State()){
            glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(false);glDisable(GL_CULL_FACE);glEnable(GL_BLEND);
            glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
            var matrix=new Matrix4f(projection).mul(view);mesh.draw(core,matrix,0);
            glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);mesh.draw(glow,matrix,0);
        }
    }
    private TargetEsp(){}
}
