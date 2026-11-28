package dev.freevisuals.client.render;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import java.util.*;

/** Loaded-world, block-occluded prediction. Inaccuracy, enchantments and server plugins may differ. */
public final class Trajectories {
 private static final NativeMesh mesh=new NativeMesh();private static final NativeMesh.Builder geometry=new NativeMesh.Builder();
 public record Physics(double speed,double gravity,double drag,double pitchOffset){}
 public static Physics physics(ItemStack stack,int charge,boolean using){var item=stack.getItem();if(item instanceof BowItem){float p=using?BowItem.getPowerForTime(charge):1;return new Physics(p*3,.05,.99,0);}if(item instanceof CrossbowItem&&!CrossbowItem.isCharged(stack))return null;if(item instanceof CrossbowItem)return new Physics(3.15,.05,.99,0);if(item instanceof TridentItem)return new Physics(2.5,.05,.99,0);if(stack.is(Items.ENDER_PEARL)||stack.is(Items.SNOWBALL)||stack.is(Items.EGG))return new Physics(1.5,.03,.99,0);if(item instanceof ThrowablePotionItem)return new Physics(.5,.05,.99,-20);if(stack.is(Items.EXPERIENCE_BOTTLE))return new Physics(.7,.07,.99,-20);return null;}
 public static Vec3 step(Vec3 velocity,double drag,double gravity){return velocity.scale(drag).add(0,-gravity,0);}
 public static boolean enabled(){return FreeVisualsClient.CONFIG.enabled("trajectories");}
 public static void render(Matrix4fc projection,Matrix4fc view){var c=Minecraft.getInstance();if(!enabled()||c.level==null||c.player==null)return;geometry.clear();Vec3 camera=c.gameRenderer.getMainCamera().position();int color=0xCA000000|FreeVisualsClient.CONFIG.accent();
  if(!dev.freevisuals.client.Freecam.active()){ItemStack stack=c.player.isUsingItem()?c.player.getUseItem():c.player.getMainHandItem();Physics p=physics(stack,c.player.getTicksUsingItem(),c.player.isUsingItem());if(p==null){stack=c.player.getOffhandItem();p=physics(stack,c.player.getTicksUsingItem(),c.player.isUsingItem());}if(p!=null&&p.speed>.1){Vec3 v=Vec3.directionFromRotation((float)(c.player.getXRot()+p.pitchOffset),c.player.getYRot()).scale(p.speed).add(c.player.getDeltaMovement().multiply(1,c.player.onGround()?0:1,1));trace(c,c.player.getEyePosition().add(0,-.1,0),v,p.gravity,p.drag,camera,color,c.player);}}
  int count=0;for(var e:c.level.entitiesForRendering()){if(!(e instanceof Projectile projectile)||!(e instanceof AbstractArrow||e instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile)||e.distanceToSqr(c.player)>4096||e.getDeltaMovement().lengthSqr()<.001)continue;if(++count>24)break;double gravity=e instanceof AbstractArrow||e instanceof ThrownTrident?.05:e instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle?.07:e instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile item&&item.getItem().getItem() instanceof ThrowablePotionItem?.05:.03;trace(c,e.position(),e.getDeltaMovement(),gravity,.99,camera,color,projectile.getOwner());}
  mesh.draw(geometry,new Matrix4f(projection).mul(view),0);
 }
 private static void trace(Minecraft c,Vec3 origin,Vec3 velocity,double gravity,double drag,Vec3 camera,int color,net.minecraft.world.entity.Entity owner){Vec3 p=origin;int steps=Math.min(160,(int)(FreeVisualsClient.CONFIG.value("trajectorySeconds")*20));for(int i=0;i<steps;i++){Vec3 next=p.add(velocity);if(!c.level.hasChunkAt(BlockPos.containing(next))||next.distanceToSqr(origin)>16384)break;var block=c.level.clip(new ClipContext(p,next,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,c.player));Vec3 end=block.getType()==HitResult.Type.MISS?next:block.getLocation();boolean hit=block.getType()!=HitResult.Type.MISS;double nearest=p.distanceToSqr(end);for(var e:c.level.getEntities(owner,new AABB(p,next).inflate(.4),e->e.isAlive()&&e.isPickable()&&!(e instanceof Projectile))){var intersect=e.getBoundingBox().inflate(.2).clip(p,end);if(intersect.isPresent()&&p.distanceToSqr(intersect.get())<nearest){end=intersect.get();nearest=p.distanceToSqr(end);hit=true;}}
    geometry.line(relative(p,camera),relative(end,camera),.018f,color);if(hit){var q=relative(end,camera);geometry.line(new Vector3f(q).add(-.14f,0,0),new Vector3f(q).add(.14f,0,0),.028f,0xFFFFE3A8);geometry.line(new Vector3f(q).add(0,0,-.14f),new Vector3f(q).add(0,0,.14f),.028f,0xFFFFE3A8);break;}
    boolean water=c.level.getFluidState(BlockPos.containing(next)).is(net.minecraft.tags.FluidTags.WATER);velocity=step(velocity,water?.8:drag,gravity);p=next;
  }}
 private static Vector3f relative(Vec3 v,Vec3 camera){return new Vector3f((float)(v.x-camera.x),(float)(v.y-camera.y),(float)(v.z-camera.z));}
 private Trajectories(){}
}
