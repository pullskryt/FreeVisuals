package dev.freevisuals.client.render;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import java.util.*;

/** Smooth bundled glyphs as real depth-tested world geometry, without a background panel. */
public final class WorldTextRenderer {
    private static final int PIXELS=80;
    private FontAtlas font;
    public final class Label {
        private final Map<Integer,NativeMesh.Builder> pages=new LinkedHashMap<>();
        private final NativeMesh mesh=new NativeMesh();
        private String cached="";private int cachedColor;private float width;
        public void draw(String text,Matrix4fc matrix,float height,float maxWidth,int rgb,float alpha,float glow){
            if(text.isBlank()||alpha<.01f)return;text=dev.freevisuals.client.StreamerMode.replaceNickname(text);
            if(font==null)font=new FontAtlas(PIXELS,true);
            if(!text.equals(cached)||rgb!=cachedColor){
                pages.clear();cached=text;cachedColor=rgb;width=0;
                for(int code:text.codePoints().toArray())width+=font.advance(code);
                float pen=-width/2;
                var bounds=font.inkBounds(text);float baseline=bounds.y+bounds.height/2f;
                for(int code:text.codePoints().toArray()){
                    var glyph=font.glyph(code);float left=pen+glyph.bearingX(),top=baseline-glyph.bearingY();
                    var geometry=pages.computeIfAbsent(glyph.texture(),k->new NativeMesh.Builder());
                    glyph(geometry,left+1.4f,top-2,glyph,0xAA07040E);
                    glyph(geometry,left,top,glyph,0xFF000000|rgb);
                    pen+=glyph.advance();
                }
            }
            float scale=Math.min(height/PIXELS,maxWidth/Math.max(1,width));Matrix4f transform=new Matrix4f(matrix).scale(scale);
            for(var page:pages.entrySet())mesh.drawText(page.getValue(),transform,page.getKey(),alpha,glow);
        }
    }
    public Label label(){return new Label();}
    private static void glyph(NativeMesh.Builder geometry,float x,float top,FontAtlas.Glyph glyph,int color){
        geometry.quad(new Vector3f(x,top-glyph.h(),0),new Vector3f(x+glyph.w(),top-glyph.h(),0),new Vector3f(x+glyph.w(),top,0),new Vector3f(x,top,0),glyph.x()/(float)FontAtlas.SIZE,glyph.y()/(float)FontAtlas.SIZE,(glyph.x()+glyph.w())/(float)FontAtlas.SIZE,(glyph.y()+glyph.h())/(float)FontAtlas.SIZE,color);
    }
    public void close(){if(font!=null){font.close();font=null;}}
}
