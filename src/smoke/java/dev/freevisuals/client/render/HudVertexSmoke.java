package dev.freevisuals.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import java.nio.ByteOrder;

/** Uses Minecraft's real native buffer: a permissive recording consumer cannot detect missing UV2. */
public final class HudVertexSmoke {
    private static int checks;
    private static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    private static final ScreenRectangle BOX=new ScreenRectangle(10,20,240,90);
    private static GuiElementRenderState source(boolean clipped){return new GuiElementRenderState(){
        public RenderPipeline pipeline(){return null;}
        public TextureSetup textureSetup(){return null;}
        public ScreenRectangle bounds(){return BOX;}
        public ScreenRectangle scissorArea(){return clipped?new ScreenRectangle(22,25,205,70):null;}
        public void buildVertices(VertexConsumer out){
            for(float[] uv:new float[][]{{0,0},{0,1},{1,1},{1,0}}){
                out.addVertex(10+uv[0]*240,20+uv[1]*90,0).setUv(uv[0],uv[1]).setColor(210,180,150,255)
                    .setOverlay(7|(13<<16)).setLight((16+(int)(160*uv[0]))|((32+(int)(192*uv[1]))<<16))
                    .setNormal(0,0,1).setLineWidth(2.5f);
            }
        }
    };}
    private static void mesh(VertexFormat format,HudVisibility motion,long now,boolean clipped){
        try(var memory=new ByteBufferBuilder(65536)){
            var builder=new BufferBuilder(memory,VertexFormat.Mode.QUADS,format);
            new HudGuiElement(source(clipped),BOX,motion,now).buildVertices(builder);
            try(var mesh=builder.buildOrThrow()){
                int count=mesh.drawState().vertexCount(),stride=format.getVertexSize();
                check(count>0&&count%4==0,"Invalid native quad count");
                var bytes=mesh.vertexBuffer().order(ByteOrder.nativeOrder());
                int uv=format.getOffset(VertexFormatElement.UV0),light=format.getOffset(VertexFormatElement.UV2);
                int overlay=format.getOffset(VertexFormatElement.UV1),normal=format.getOffset(VertexFormatElement.NORMAL);
                int width=format.getOffset(VertexFormatElement.LINE_WIDTH);
                for(int i=0;i<count;i++){
                    int start=i*stride;
                    if(light>=0){
                        float u=uv>=0?bytes.getFloat(start+uv):0,v=uv>=0?bytes.getFloat(start+uv+4):0;
                        int block=Short.toUnsignedInt(bytes.getShort(start+light)),sky=Short.toUnsignedInt(bytes.getShort(start+light+2));
                        check(uv<0||Math.abs(block-(16+160*u))<=1.1f,"Block light lost while clipping/replaying HUD");
                        check(uv<0||Math.abs(sky-(32+192*v))<=1.1f,"Sky light lost while clipping/replaying HUD");
                        check(block>=16&&sky>=32,"Lighting reset to zero");
                    }
                    if(overlay>=0)check(bytes.getShort(start+overlay)==7&&bytes.getShort(start+overlay+2)==13,"Overlay lost");
                    if(normal>=0)check(bytes.get(start+normal)==0&&bytes.get(start+normal+1)==0&&bytes.get(start+normal+2)==127,"Normal lost");
                    if(width>=0)check(bytes.getFloat(start+width)==2.5f,"Line width lost");
                }
            }
        }
    }
    public static void main(String[] args){
        long ms=1_000_000;
        VertexFormat all=VertexFormat.builder().add("Position",VertexFormatElement.POSITION).add("Color",VertexFormatElement.COLOR)
            .add("UV0",VertexFormatElement.UV0).add("UV1",VertexFormatElement.UV1).add("UV2",VertexFormatElement.UV2)
            .add("Normal",VertexFormatElement.NORMAL).padding(1).add("LineWidth",VertexFormatElement.LINE_WIDTH).build();
        for(var format:new VertexFormat[]{DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,DefaultVertexFormat.POSITION_COLOR_LIGHTMAP,
                DefaultVertexFormat.POSITION_TEX_COLOR,DefaultVertexFormat.POSITION_COLOR,DefaultVertexFormat.NEW_ENTITY,all}){
            for(boolean clipped:new boolean[]{false,true}){
                var motion=new HudVisibility();motion.update(true,0,380*ms,true);
                mesh(format,motion,50*ms,clipped); // First frames after joining a world: the reported crash.
                mesh(format,motion,220*ms,clipped); // Unwrapped steady state.
                motion.update(false,1000*ms,380*ms,true);
                mesh(format,motion,1000*ms,clipped);
                mesh(format,motion,1150*ms,clipped);
                mesh(format,motion,1370*ms,clipped);
            }
        }
        System.out.println("HUD_NATIVE_VERTEX_OK assertions="+checks+"; native Minecraft buffers; opening, steady, shatter; UV2, overlay, normals, line width; Minecraft not launched");
    }
}
