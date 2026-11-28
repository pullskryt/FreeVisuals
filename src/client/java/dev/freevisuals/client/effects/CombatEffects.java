package dev.freevisuals.client.effects;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;

/** Trigger on server damage/death notifications, not on an unconfirmed swing. */
public final class CombatEffects {
    private static final Map<Integer,Long> attacks=new HashMap<>(),credits=new HashMap<>(),deaths=new HashMap<>();
    public static void attack(Entity entity){if(entity instanceof LivingEntity)attacks.put(entity.getId(),System.nanoTime());}
    public static void damage(ClientboundDamageEventPacket packet){
        var c=Minecraft.getInstance();if(c.level==null||c.player==null)return;Entity target=c.level.getEntity(packet.entityId());if(target==null)return;
        if(target==c.player)ModelImpact.receive(packet);
        long now=System.nanoTime();boolean local=packet.sourceCauseId()==c.player.getId()||packet.sourceDirectId()==c.player.getId();
        if(!local&&packet.sourceCauseId()<0&&now-attacks.getOrDefault(target.getId(),0L)<1_500_000_000L)local=true;
        attacks.remove(target.getId());if(!local){credits.remove(target.getId());return;}credits.put(target.getId(),now);
        var s=FreeVisualsClient.CONFIG;dev.freevisuals.client.render.HitMarker.pulse();WorldEffects.hit(target);EffectSounds.trigger(false);
        if(s.enabled("projectileImpact")&&packet.sourceDirectId()!=packet.sourceCauseId()){WorldEffects.spawn(WorldEffects.Kind.HIT,target.position().add(0,target.getBbHeight()*.5,0),.65,.85,2);}
        if(s.enabled("hitParticles"))for(int i=0;i<s.integer("hitParticleCount");i++)c.level.addParticle(switch(s.integer("hitParticleType")){case 1->ParticleTypes.END_ROD;case 2->ParticleTypes.HEART;default->ParticleTypes.CRIT;},target.getX()+(Math.random()-.5)*target.getBbWidth(),target.getY()+target.getBbHeight()*.5,target.getZ()+(Math.random()-.5)*target.getBbWidth(),(Math.random()-.5)*.12,Math.random()*.1,(Math.random()-.5)*.12);
    }
    public static void fakeHit(Entity entity){dev.freevisuals.client.render.HitMarker.pulse();WorldEffects.hit(entity);EffectSounds.trigger(false);}
    public static void death(Entity entity){if(entity==null)return;long now=System.nanoTime();if(now-credits.getOrDefault(entity.getId(),0L)>6_000_000_000L||deaths.containsKey(entity.getId()))return;deaths.put(entity.getId(),now);credits.remove(entity.getId());WorldEffects.kill(entity);EffectSounds.trigger(true);}
    public static void tick(){long now=System.nanoTime();attacks.values().removeIf(t->now-t>2_000_000_000L);credits.values().removeIf(t->now-t>6_000_000_000L);deaths.values().removeIf(t->now-t>10_000_000_000L);}
    public static void reset(){attacks.clear();credits.clear();deaths.clear();ModelImpact.reset();ChunkAnimation.reset();}
    private CombatEffects(){}
}
