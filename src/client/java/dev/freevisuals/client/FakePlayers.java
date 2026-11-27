package dev.freevisuals.client;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.StringReader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import java.util.*;
public final class FakePlayers {
 public static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND};
 private static int deathTicks,refillTicks;private static EquipmentSlot refillSlot;private static ItemStack refill=ItemStack.EMPTY;private static long lastHit;
 private static RemotePlayer fake;private static ClientLevel world;private static int signature,nextId=-1_200_000;private static final Map<EquipmentSlot,ItemStack> copied=new EnumMap<>(EquipmentSlot.class);
 public static ItemStack parse(String value)throws Exception {return parse(value,Minecraft.getInstance().level.registryAccess());}
 public static ItemStack parse(String value,net.minecraft.core.HolderLookup.Provider provider)throws Exception {if(value.isBlank())return ItemStack.EMPTY;var reader=new StringReader(value);var parsed=new ItemParser(provider).parse(reader);if(reader.canRead())throw new IllegalArgumentException("Лишний текст после предмета");return new ItemStack(parsed.item(),1,parsed.components());}
 public static boolean isFake(Entity entity){return entity==fake&&fake!=null;}
 public static RemotePlayer actor(){return fake;}
 public static ItemStack configured(int index){try{var parsed=parse(FreeVisualsClient.CONFIG.fakeGear[index]);var original=copied.get(SLOTS[index]);return original!=null&&original.is(parsed.getItem())?original.copy():parsed;}catch(Exception ignored){return ItemStack.EMPTY;}}
 public static ItemStack preview(int index,String command){try{var stack=parse(command);var clone=copied.get(SLOTS[index]);return clone!=null&&command.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(clone.getItem()).toString())?clone.copy():stack;}catch(Exception ignored){try{return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(command.split("\\[",2)[0])).getDefaultInstance();}catch(Exception e){return ItemStack.EMPTY;}}}
 public static void update()throws Exception{var c=Minecraft.getInstance();var position=fake!=null&&world==c.level?fake.position():null;float rotation=fake==null?0:fake.getYRot();spawn();if(position!=null){fake.setPos(position);fake.setYRot(rotation);fake.setYHeadRot(rotation);}}
 public static void remove(){if(fake!=null&&world!=null&&world.getEntity(fake.getId())==fake)world.removeEntity(fake.getId(),Entity.RemovalReason.DISCARDED);fake=null;world=null;deathTicks=refillTicks=0;refill=ItemStack.EMPTY;}
 public static void copyGear(){var c=Minecraft.getInstance();if(c.player==null)return;copied.clear();for(int i=0;i<6;i++){var stack=c.player.getItemBySlot(SLOTS[i]).copy();copied.put(SLOTS[i],stack);FreeVisualsClient.CONFIG.fakeGear[i]=stack.isEmpty()?"":net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}}
 public static void spawn()throws Exception {
  var c=Minecraft.getInstance();if(c.player==null||c.level==null)throw new IllegalStateException("Нужно войти в мир");var s=FreeVisualsClient.CONFIG;ItemStack[] gear=new ItemStack[6];for(int i=0;i<6;i++){gear[i]=parse(s.fakeGear[i]);var copy=copied.get(SLOTS[i]);if(copy!=null&&s.fakeGear[i].equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(copy.getItem()).toString()))gear[i]=copy.copy();}
  remove();String name=s.fakeName.isBlank()?"FreeVisuals":s.fakeName;var profile=new GameProfile(UUID.nameUUIDFromBytes(("FreeVisualsFake:"+name).getBytes(java.nio.charset.StandardCharsets.UTF_8)),name);
  fake=new RemotePlayer(c.level,profile){@Override public boolean isPushable(){return false;}@Override protected void pushEntities(){}};world=c.level;while(world.getEntity(nextId)!=null)nextId--;fake.setId(nextId--);var target=c.player.position().add(new net.minecraft.world.phys.Vec3(-Math.sin(Math.toRadians(c.player.getYRot())),0,Math.cos(Math.toRadians(c.player.getYRot()))).scale(3));var collision=c.level.clip(new net.minecraft.world.level.ClipContext(c.player.getEyePosition(),target.add(0,1.5,0),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,c.player));if(collision.getType()!=net.minecraft.world.phys.HitResult.Type.MISS)target=collision.getLocation().subtract(c.player.getLookAngle().scale(.8)).add(0,-1.5,0);
  fake.setPos(target);fake.setYRot(c.player.getYRot()+180);fake.setYHeadRot(fake.getYRot());fake.setNoGravity(true);fake.setCustomName(net.minecraft.network.chat.Component.literal(name));fake.setCustomNameVisible(true);fake.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION).setBaseValue(8);fake.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(s.value("fakeHealth"));fake.setHealth((float)s.value("fakeHealth"));for(int i=0;i<6;i++)fake.setItemSlot(SLOTS[i],gear[i]);world.addEntity(fake);signature=Objects.hash(name,Arrays.hashCode(s.fakeGear));
 }
 public static void tick(Minecraft c){var s=FreeVisualsClient.CONFIG;if(!s.enabled("fakePlayer")||c.player==null||c.level==null){remove();return;}
  if(world!=c.level||fake==null||signature!=Objects.hash(s.fakeName.isBlank()?"FreeVisuals":s.fakeName,Arrays.hashCode(s.fakeGear)))try{spawn();}catch(Exception e){s.set("fakePlayer",0);FreeVisualsClient.LOG.warn("Fake Player could not be created: {}",e.getMessage());return;}
  if(fake==null||c.isPaused())return;if(deathTicks>0){if(--deathTicks==0){var position=fake.position();float yaw=fake.getYRot();try{spawn();fake.setPos(position);fake.setYRot(yaw);fake.setYHeadRot(yaw);}catch(Exception e){s.set("fakePlayer",0);}}return;}
  if(fake.getMaxHealth()!=s.value("fakeHealth")){fake.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(s.value("fakeHealth"));fake.setHealth(fake.getMaxHealth());}
  if(fake.isRemoved()){try{spawn();}catch(Exception e){s.set("fakePlayer",0);}return;}if(refillTicks>0&&--refillTicks==0&&!refill.isEmpty()){fake.setItemSlot(refillSlot,refill.copy());refill=ItemStack.EMPTY;}
  if(fake.getHealth()>0&&fake.getHealth()<fake.getMaxHealth()&&fake.tickCount%10==0)fake.setHealth(Math.min(fake.getMaxHealth(),fake.getHealth()+1));
 }
 public static void hit(){if(fake==null||deathTicks>0)return;long now=System.nanoTime();if(now-lastHit<100_000_000L)return;lastHit=now;var s=FreeVisualsClient.CONFIG;EquipmentSlot slot=null;for(var hand:new EquipmentSlot[]{EquipmentSlot.OFFHAND,EquipmentSlot.MAINHAND})if(fake.getItemBySlot(hand).is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)){slot=hand;break;}
  if(slot==null&&s.enabled("fakeInfiniteTotems")&&!refill.isEmpty()){slot=refillSlot;fake.setItemSlot(slot,refill.copy());}
  var result=FakeCombat.damage(fake.getHealth(),fake.getAbsorptionAmount(),(float)s.value("fakeDamage"),slot!=null);fake.hurtTime=10;fake.invulnerableTime=10;fake.setAbsorptionAmount(result.absorption());fake.setHealth(result.health());dev.freevisuals.client.effects.CombatEffects.fakeHit(fake);
  if(result.totem()){var stack=fake.getItemBySlot(slot);if(s.enabled("fakeInfiniteTotems")){refill=stack.copy();refill.setCount(1);refillSlot=slot;refillTicks=3;}stack.shrink(1);fake.setItemSlot(slot,stack);var c=Minecraft.getInstance();c.particleEngine.createTrackingEmitter(fake,net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING,30);dev.freevisuals.client.effects.TotemEffects.pop(fake);if(dev.freevisuals.client.effects.TotemEffects.replacesSound())dev.freevisuals.client.effects.TotemEffects.play(fake.getX(),fake.getY(),fake.getZ());else c.level.playLocalSound(fake.getX(),fake.getY(),fake.getZ(),net.minecraft.sounds.SoundEvents.TOTEM_USE,net.minecraft.sounds.SoundSource.PLAYERS,1,1,false);}
  else if(result.death()){deathTicks=20;fake.deathTime=0;dev.freevisuals.client.effects.WorldEffects.kill(fake);dev.freevisuals.client.effects.EffectSounds.trigger(true);}
 }
 private FakePlayers(){}
}
