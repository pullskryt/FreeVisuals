package dev.freevisuals.client.render;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.BufferUtils;
import java.nio.ByteBuffer;
import static org.lwjgl.opengl.GL33.*;

/** Real alpha-layer fragment shader: no world rectangles, no parent restoration, bounded lifetime. */
public final class AlphaTenGlSmoke {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static int[] pixel(int x,int y,int h){ByteBuffer b=BufferUtils.createByteBuffer(4);glReadPixels(x,h-y-1,1,1,GL_RGBA,GL_UNSIGNED_BYTE,b);return new int[]{b.get(0)&255,b.get(1)&255,b.get(2)&255,b.get(3)&255};}
    public static void main(String[] args){
        check(GLFW.glfwInit(),"GLFW");GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);long window=GLFW.glfwCreateWindow(640,400,"FreeVisuals HUD transitions test (hidden)",0,0);check(window!=0,"Hidden GL context");
        try{
            GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();int w=640,h=400;
            int target=glGenTextures();glBindTexture(GL_TEXTURE_2D,target);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            var r=new GlassRenderer();r.beginTarget(target,w,h,1);r.solid(0,0,w,h,0,0xFF204830);
            int layer=glGenTextures();glBindTexture(GL_TEXTURE_2D,layer);var rgba=BufferUtils.createByteBuffer(16*16*4);for(int y=0;y<16;y++)for(int x=0;x<16;x++){boolean visible=x>=4&&x<12&&y>=4&&y<12;rgba.put((byte)(y<8?220:40)).put((byte)70).put((byte)(y<8?80:230)).put((byte)(visible?255:0));}rgba.flip();glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,16,16,0,GL_RGBA,GL_UNSIGNED_BYTE,rgba);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            GlassShards.layer("hud-test",layer,w,h,150,120,128,128,1);GlassShards.finish("hud-test",150,120,128,128,0);
            var corner=pixel(155,125,h);check(corner[0]==32&&corner[1]==72&&corner[2]==48,"Transparent HUD replaced world with a rectangular screenshot");var top=pixel(214,164,h);var bottom=pixel(214,208,h);check(top[0]>180&&bottom[2]>180,"HUD layer flipped or texture sampled in screen coordinates");
            r.beginTarget(target,w,h,1);r.solid(0,0,w,h,0,0xFF426A83);GlassShards.finish("hud-test",150,120,128,128,.5f);var outside=pixel(20,20,h);check(outside[0]==66&&outside[1]==106,"Fragments restored a stale world frame");check(glGetError()==GL_NO_ERROR,"Shatter GL error");
            int skin=glGenTextures();glBindTexture(GL_TEXTURE_2D,skin);var skinPixels=BufferUtils.createByteBuffer(64*64*4);for(int yy=0;yy<64;yy++)for(int xx=0;xx<64;xx++){boolean face=xx>=8&&xx<16&&yy>=8&&yy<16;skinPixels.put((byte)230).put((byte)75).put((byte)90).put((byte)(face?255:0));}skinPixels.flip();glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,64,64,0,GL_RGBA,GL_UNSIGNED_BYTE,skinPixels);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            for(float scale:new float[]{.25f,.375f,.5f,1,2}){r.beginTarget(target,w,h,1);r.solid(0,0,w,h,0,0xFF204830);r.skinHead(skin,20,20,18*scale,4*scale);var center=pixel(20+(int)(9*scale),20+(int)(9*scale),h);check(center[0]>160,"Rounded Near HUD skin disappeared at scale "+scale);}glDeleteTextures(skin);
            GlassShards.begin("hud-test",false);check(!glIsTexture(layer),"Closing HUD texture leaked");glDeleteTextures(target);
            System.out.println("ALPHA10_GL_OK real alpha-preserving shard shader, UV orientation, live background, resource release; Minecraft not launched");
        }finally{GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();}
    }
}
