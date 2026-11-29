package dev.freevisuals.client.notifications;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.*;
import static dev.freevisuals.client.notifications.AlertRule.Metric;

public final class PlayerAlerts {
 private static final AlertEngine ENGINE=new AlertEngine();
 public static void tick(Minecraft c){var s=FreeVisualsClient.CONFIG;var p=c.player;if(s==null||p==null||c.level==null||!p.isAlive()||p.isCreative()||p.isSpectator()||!s.enabled("notifyPlayer")){ENGINE.reset();return;}
  var values=new EnumMap<Metric,AlertEngine.Reading>(Metric.class);values.put(Metric.HEALTH,new AlertEngine.Reading(p.getHealth(),"Здоровье","health"));values.put(Metric.HUNGER,new AlertEngine.Reading(p.getFoodData().getFoodLevel(),"Голод","hunger"));
  for(var slot:new EquipmentSlot[]{EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND})durability(values,Metric.TOOL,p.getItemBySlot(slot),slot.name());for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET})durability(values,Metric.ARMOR,p.getItemBySlot(slot),slot.name());
  if(p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER))values.put(Metric.AIR,new AlertEngine.Reading(Math.max(0,100.0*p.getAirSupply()/Math.max(1,p.getMaxAirSupply())),"Воздух","air"));
  int free=0;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).isEmpty())free++;values.put(Metric.SPACE,new AlertEngine.Reading(free,"Свободных слотов","inventory"));String session=p.getUUID()+"/"+System.identityHashCode(c.level);
  for(var event:ENGINE.update(s.alertRules,new AlertEngine.Sample(session,true,values),System.nanoTime())){var rule=event.rule();var type=switch(rule.severity()){case 0->NotificationFeed.Type.INFO;case 2->NotificationFeed.Type.ERROR;default->NotificationFeed.Type.WARNING;};Notifications.post(type,NotificationFeed.Channel.PLAYER,rule.title(),event.body(),NotificationFeed.Action.HISTORY,rule.sound());}
 }
 private static void durability(Map<Metric,AlertEngine.Reading> values,Metric metric,ItemStack stack,String slot){if(!stack.isDamageableItem())return;double remaining=100.0*(stack.getMaxDamage()-stack.getDamageValue())/stack.getMaxDamage();var previous=values.get(metric);if(previous==null||remaining<previous.value())values.put(metric,new AlertEngine.Reading(remaining,stack.getHoverName().getString(),slot+"/"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())));}
 private PlayerAlerts(){}
}
