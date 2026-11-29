package dev.freevisuals.client.effects;
import com.mojang.blaze3d.opengl.GlTexture;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import java.util.*;
/** Skin-clad model pieces; no entity removal and no changes to world state. */
public final class DeathFragments {
 private record Burst(Vec3 center,net.minecraft.resources.Identifier skin,float yaw,long born){}
 private static final List<Burst> bursts=new ArrayList<>();private static final NativeMesh mesh=new NativeMesh();private static final NativeMesh.Builder body=new NativeMesh.Builder();
 public static void spawn(Entity e){if(!(e instanceof AbstractClientPlayer p))return;if(bursts.size()>=12)bursts.removeFirst();bursts.add(new Burst(e.position(),p.getSkin().body().texturePath(),e.getYRot(),System.nanoTime()));}
 public static void reset(){bursts.clear();}
 public static boolean active(){long now=System.nanoTime();bursts.removeIf(b->now-b.born>2_000_000_000L);return !bursts.isEmpty()&&dev.freevisuals.client.FreeVisualsClient.CONFIG.enabled("killEffects");}
 public static void render(Matrix4fc projection,Matrix4fc view){if(!active())return;var c=Minecraft.getInstance();Vec3 camera=c.gameRenderer.getMainCamera().position();for(var b:bursts){if(b.center.distanceToSqr(camera)>4096)continue;if(!(c.getTextureManager().getTexture(b.skin).getTexture() instanceof GlTexture skin))continue;float t=(System.nanoTime()-b.born)/1e9f,alpha=Math.clamp((2-t)*1.4f,0,1);body.clear();
   build(body,new Vector3f((float)(b.center.x-camera.x),(float)(b.center.y-camera.y),(float)(b.center.z-camera.z)),b.yaw,t,alpha);
   mesh.draw(body,new Matrix4f(projection).mul(view),skin.glId());
  }}
 public static void build(NativeMesh.Builder out,Vector3f center,float yaw,float t,float alpha){
   float[][] parts={{0,1.5f,.5f,.5f,.5f,0,0},{0,.9f,.5f,.75f,.25f,16,16},{-.4f,1,.25f,.75f,.25f,40,16},{.4f,1,.25f,.75f,.25f,32,48},{-.15f,.25f,.25f,.75f,.25f,0,16},{.15f,.25f,.25f,.75f,.25f,16,48}};
   for(int i=0;i<parts.length;i++){float[] p=parts[i];float side=i%2==0?-1:1;var m=new Matrix4f().translation(center.x+p[0]+side*t*(.25f+i*.045f),center.y+p[1]+t*.7f-t*t*.6f,center.z+(i-2)*t*.12f).rotateY((float)Math.toRadians(-yaw)+side*t*1.8f).rotateZ(side*t*.65f).scale(1/16f);MiniModel.cube(out,m,-p[2]*8,-p[3]*8,-p[4]*8,p[2]*16,p[3]*16,p[4]*16,(int)p[5],(int)p[6],((int)(alpha*255)<<24)|0xFFFFFF);}
 }
 private DeathFragments(){}
}
