package dev.freevisuals.client;

import net.minecraft.client.Minecraft;
import java.util.*;

/** Physical key edges only. Never sends while typing or using another screen. */
public final class ChatMacros {
    private static final Map<String,Boolean> previous=new HashMap<>();
    private static long lastSent;
    public static void tick(Minecraft client){
        boolean allowed=client.screen==null&&client.player!=null&&client.getConnection()!=null;
        for(var bind:collect(FreeVisualsClient.CONFIG.chatBinds,FreeVisualsClient::down,allowed,System.nanoTime())){
            if(bind.message().startsWith("/"))client.getConnection().sendCommand(bind.message().substring(1));else client.getConnection().sendChat(bind.message());
        }
    }
    public static List<dev.freevisuals.client.config.ChatBind> collect(List<dev.freevisuals.client.config.ChatBind> binds,java.util.function.IntPredicate keys,boolean allowed,long now){
        List<dev.freevisuals.client.config.ChatBind> triggered=new ArrayList<>();
        Set<String> alive=new HashSet<>();
        for(var bind:binds){
            alive.add(bind.id());boolean down=bind.key()>=32&&keys.test(bind.key()),was=previous.getOrDefault(bind.id(),false);previous.put(bind.id(),down);
            if(!down||was||!allowed||now-lastSent<250_000_000L||bind.message().isBlank()||bind.message().equals("/"))continue;
            triggered.add(bind);lastSent=now;
        }
        previous.keySet().retainAll(alive);
        return triggered;
    }
    private ChatMacros(){}
}
