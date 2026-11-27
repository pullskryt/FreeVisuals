package dev.freevisuals.client.config;

import org.lwjgl.glfw.GLFW;
import java.util.UUID;

public record ChatBind(String id,int key,String message) {
    public ChatBind {
        try{UUID.fromString(id);}catch(Exception e){id=UUID.randomUUID().toString();}
        if(key<GLFW.GLFW_KEY_SPACE||key>GLFW.GLFW_KEY_LAST)key=GLFW.GLFW_KEY_UNKNOWN;
        message=message==null?"":message.replaceAll("[\\p{Cntrl}]"," ").strip();
        if(message.codePointCount(0,message.length())>256)message=message.substring(0,message.offsetByCodePoints(0,256));
    }
    public static ChatBind create(int key,String message){return new ChatBind(UUID.randomUUID().toString(),key,message);}
}
