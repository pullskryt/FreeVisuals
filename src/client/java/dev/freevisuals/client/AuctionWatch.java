package dev.freevisuals.client;

import java.text.Normalizer;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

/** Reads only item data already visible in the current auction GUI. No clicks or requests. */
public final class AuctionWatch {
    private static Object menu;private static String filter="";private static final Set<String> seen=new HashSet<>();private static int ticks;
    public static String normalize(String text){return Normalizer.normalize(text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("§.","").strip();}
    public static boolean matches(String text,String query){String value=normalize(text),q=normalize(query);return !q.isBlank()&&Arrays.stream(q.split("\\s+")).allMatch(value::contains);}
    public static void tick(Minecraft c){
        var s=FreeVisualsClient.CONFIG;String f=s.auctionTitle+"\n"+s.auctionQuery;
        if(!s.enabled("auctionWatch")||s.auctionTitle.isBlank()||s.auctionQuery.isBlank()||c.player==null||!(c.screen instanceof AbstractContainerScreen<?> screen)||!normalize(screen.getTitle().getString()).contains(normalize(s.auctionTitle))){menu=null;seen.clear();return;}
        if(menu!=screen.getMenu()||!filter.equals(f)){menu=screen.getMenu();seen.clear();filter=f;ticks=0;}
        if(++ticks%10!=0)return;int count=0;String first="";
        for(var slot:screen.getMenu().slots){if(slot.container==c.player.getInventory()||!slot.hasItem())continue;var stack=slot.getItem();StringBuilder text=new StringBuilder(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).append(' ').append(stack.getHoverName().getString());
            for(var line:stack.getTooltipLines(Item.TooltipContext.of(c.level),c.player,TooltipFlag.NORMAL))text.append(' ').append(line.getString());
            if(!matches(text.toString(),s.auctionQuery))continue;String key=slot.index+":"+stack.getCount()+":"+text;
            if(seen.add(key)){count++;if(first.isEmpty())first=stack.getHoverName().getString();}
        }
        if(seen.size()>2048)seen.clear();
        if(count>0){String message=first+(count>1?" · ещё "+(count-1):"");dev.freevisuals.client.notifications.Notifications.post(dev.freevisuals.client.notifications.NotificationFeed.Type.SUCCESS,dev.freevisuals.client.notifications.NotificationFeed.Channel.AUCTION,"Товар найден",message);if(!s.enabled("notifications"))c.gui.getChat().addMessage(Component.literal("[FV Аукцион] "+message));}
    }
    private AuctionWatch(){}
}
