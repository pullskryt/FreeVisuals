package dev.freevisuals.client.cosmetic;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.NativeMesh;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
public final class Rooster {
 private static final NativeMesh MESH=new NativeMesh();private static final NativeMesh.Builder MODEL=new NativeMesh.Builder();private static long next;
 private static void box(float x,float y,float z,float a,float b,float c,float radius,int color){PetModels.rounded(MODEL,new Vector3f(x,y,z),new Vector3f(a,b,c),radius,color);}
 static{
 box(0,.68f,.025f,.19f,.155f,.19f,.075f,0xF0D9B2);box(0,.84f,-.075f,.14f,.145f,.14f,.065f,0xFFF1D9);
 for(int side:new int[]{-1,1}){box(side*.185f,.67f,.025f,.035f,.10f,.13f,.025f,0xAE663A);for(int i=0;i<3;i++)box(side*.207f,.70f-i*.038f,.04f+i*.015f,.012f,.018f,.085f,.01f,0xD89752);
 box(side*.075f,.88f,-.209f,.028f,.035f,.01f,.014f,0x292236);box(side*.075f-.008f,.89f,-.221f,.007f,.009f,.003f,.003f,0xFFFFFF);
 box(side*.085f,.495f,-.025f,.021f,.04f,.02f,.01f,0xE2A43B);for(int toe=0;toe<3;toe++)box(side*.085f+(toe-1)*.024f,.466f,-.07f,.012f,.014f,.055f,.009f,0xEAB44C);}
 box(0,.815f,-.24f,.06f,.035f,.055f,.012f,0xE9A637);box(0,.787f,-.232f,.048f,.012f,.043f,.007f,0xB8752A);
 for(int i=0;i<3;i++)box(0,1.006f+(i==1?.024f:0),-.145f+i*.064f,.025f,.052f,.038f,.023f,0xD94F62);
 for(int side:new int[]{-1,1})box(side*.028f,.756f,-.185f,.028f,.052f,.022f,.018f,0xD94F62);
 for(int i=0;i<5;i++){float spread=(i-2)*.046f;box(spread,.79f+(2-Math.abs(i-2))*.036f,.23f,.025f,.145f,.045f,.023f,i%2==0?0x31747B:0x344B68);box(spread,.89f+(2-Math.abs(i-2))*.036f,.268f,.022f,.05f,.055f,.02f,0x408E87);}
 }
 public static NativeMesh.Builder model(){return MODEL;}
 public static void tick(Minecraft c){var s=FreeVisualsClient.CONFIG;if(!s.enabled("roosterHat")||!s.enabled("roosterSounds")||c.player==null||c.isPaused()){next=0;return;}long now=System.nanoTime();if(next==0)next=now+(12+java.util.concurrent.ThreadLocalRandom.current().nextInt(20))*1_000_000_000L;if(now>=next){var event=net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("freevisuals","rooster"));c.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(event,1,(float)s.value("roosterVolume")/100));next=0;}}
 public static void render(Matrix4fc matrix,float time){org.lwjgl.opengl.GL33.glDepthMask(true);MESH.draw(MODEL,new Matrix4f(matrix).rotateY((float)Math.sin(time*.7f)*.1f),0,1);org.lwjgl.opengl.GL33.glDepthMask(false);}
 private Rooster(){}
}
