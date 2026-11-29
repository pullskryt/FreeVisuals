package dev.freevisuals.client.input;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.notifications.Notifications;
import net.minecraft.client.Minecraft;
import java.util.*;

/** Separate module switches from action keys. PRESS edges are sampled even while a GUI owns input. */
public final class FeatureBindings {
 public static final Map<String,Double> NEUTRAL=Map.of("uiStyle",0d,"hudScale",100d,"glow",0d,"fireReduction",0d);
 public static Map<String,Option> definitions(){var list=new LinkedHashMap<String,Option>();for(String page:List.of("effects","helpers","interface","theme"))for(var group:Modules.forPage(page))for(var module:group.modules())list.put(module.key(),module.root());for(var option:Catalog.options().toList())if(option.kind()==Option.Kind.TOGGLE&&dev.freevisuals.client.Edition.allowed(option.key()))list.putIfAbsent(option.key(),option);return list;}
 public static boolean valid(int key){return key==-1||key>=32&&key<=348||key<=-100&&key>=-107||key==-110||key==-111;}
 public static boolean enabled(Settings s,String key){return Catalog.find(key).kind()==Option.Kind.TOGGLE?s.enabled(key):!s.disabledFeatures.contains(key);}
 public static boolean toggle(Settings s,String key){if(!definitions().containsKey(key))return false;if(Catalog.find(key).kind()==Option.Kind.TOGGLE)s.toggle(key);else if(!s.disabledFeatures.remove(key))s.disabledFeatures.add(key);boolean on=enabled(s,key);if(key.equals("mediaPrimaryHud"))s.mediaPrimaryEnabled=on;if(on&&(key.equals("mediaPrimaryHud")||key.matches("media[2-8]Hud")))s.set("mediaHud",1);return on;}
 public static String conflict(Settings s,String key,int code){if(!valid(code))return "Нужна клавиша, кнопка мыши или колесо";if(code==-1)return "";for(var mapping:new net.minecraft.client.KeyMapping[]{FreeVisualsClient.ROOM_TALK,FreeVisualsClient.ROOM_MARK})if(mapping!=null){var physical=net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(mapping);int reserved=physical.getType()==com.mojang.blaze3d.platform.InputConstants.Type.MOUSE?-100-physical.getValue():physical.getValue();if(reserved==code)return "Клавиша назначена голосовому чату или метке комнаты";}return s.conflicts("feature:"+key,code)?"Клавиша уже назначена в FreeVisuals":"";}
 public static final class Edges {private final Set<Integer> held=new HashSet<>();public boolean event(int key,int action,boolean allowed){if(action==0){held.remove(key);return false;}return action==1&&held.add(key)&&allowed;}public void clear(){held.clear();}}
 private static final Edges EDGES=new Edges();private static long scrollAt;
 private static boolean allowed(Minecraft c){return FreeVisualsClient.CONFIG!=null&&c.player!=null&&c.level!=null&&c.screen==null&&c.isWindowActive();}
 public static void input(int key,int action){var c=Minecraft.getInstance();if(EDGES.event(key,action,allowed(c)))trigger(key);}
 public static void scroll(double amount){var c=Minecraft.getInstance();if(amount!=0&&allowed(c)){long now=System.nanoTime();if(now-scrollAt>=150_000_000L){scrollAt=now;trigger(amount>0?-110:-111);}}}
 private static void trigger(int code){var s=FreeVisualsClient.CONFIG;for(var bind:new ArrayList<>(s.featureBinds.entrySet()))if(bind.getValue()==code){boolean on=toggle(s,bind.getKey());FreeVisualsClient.safeSave();Notifications.module(Catalog.find(bind.getKey()).title(),on);}}
 public static void tick(Minecraft c){if(!c.isWindowActive())EDGES.clear();}
 private FeatureBindings(){}
}
