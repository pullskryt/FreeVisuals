package dev.freevisuals.client.render;
import dev.freevisuals.client.FreeVisualsClient;import net.minecraft.client.Minecraft;import net.minecraft.world.phys.Vec3;import org.joml.Matrix4f;import org.joml.Matrix4fc;import org.joml.Vector3f;import java.util.*;import static org.lwjgl.opengl.GL33.*;
/** Bounded reusable labels: no new GPU buffers on each marker or frame. */
public final class RoomMarkerLabels {
 private static final WorldTextRenderer TEXT=new WorldTextRenderer();private static final List<WorldTextRenderer.Label> LABELS=new ArrayList<>();
 private static WorldTextRenderer.Label label(int n){n%=40;while(LABELS.size()<=n)LABELS.add(TEXT.label());return LABELS.get(n);}
 public static void render(Matrix4fc projection,Matrix4fc view){var service=FreeVisualsClient.ROOMS;var client=Minecraft.getInstance();if(service==null||client.level==null)return;var camera=client.gameRenderer.getMainCamera();var position=camera.position();String world=client.level.dimension().identifier().toString();Matrix4f pv=new Matrix4f(projection).mul(view);int index=0;glEnable(GL_BLEND);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);glDepthMask(false);
  glEnable(GL_DEPTH_TEST);for(var mark:service.marks()){if(!mark.world().equals(world))continue;double distance=position.distanceTo(new Vec3(mark.x(),mark.y(),mark.z()));if(distance>512)continue;float size=(float)Math.max(.12,Math.min(5,distance*.013));Matrix4f matrix=new Matrix4f(pv).translate((float)(mark.x()-position.x),(float)(mark.y()+2.9-position.y),(float)(mark.z()-position.z)).rotate(camera.rotation());label(index++).draw(dev.freevisuals.client.StreamerMode.displayName(mark.name())+" · "+Math.round(distance)+" м",matrix,size,size*18,0xF1E4FF,1,.1f);}
  glDisable(GL_DEPTH_TEST);for(var point:service.visibleWaypoints()){if(!point.world().equals(world))continue;Vector3f relative=new Vector3f((float)(point.x()-position.x),(float)(point.y()+1-position.y),(float)(point.z()-position.z));float distance=relative.length();if(distance<1)continue;if(distance>128)relative.mul(128/distance);float size=Math.max(.12f,relative.length()*.013f),radius=Math.max(.65f,relative.length()*.025f);relative.fma(radius*1.8f,new Vector3f(0,1,0).rotate(camera.rotation()));Matrix4f matrix=new Matrix4f(pv).translate(relative).rotate(camera.rotation());label(index++).draw(point.name()+" · "+Math.round(distance)+" м",matrix,size,size*22,0xF1E4FF,1,.15f);}
  glEnable(GL_DEPTH_TEST);
 }
 private RoomMarkerLabels(){}
}
