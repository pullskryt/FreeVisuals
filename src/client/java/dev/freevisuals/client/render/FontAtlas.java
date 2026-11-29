package dev.freevisuals.client.render;

import org.lwjgl.BufferUtils;
import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.*;
import static org.lwjgl.opengl.GL33.*;

/** Glyphs are rasterized at the actual framebuffer pixel size, never minified from a large atlas. */
final class FontAtlas {
    static final int SIZE=1024;
    record Glyph(int texture,int x,int y,int w,int h,int bearingX,int bearingY,float advance) {}
    private final Font font;
    private final java.awt.font.FontRenderContext context;
    final float ascent,lineHeight;
    private int texture;
    private final java.util.List<Integer> textures=new ArrayList<>();
    private final Map<Integer,Float> advances=new HashMap<>();
    private final Map<Integer,Glyph> glyphs=new HashMap<>();
    private int cursorX=1,cursorY=1,rowHeight;
    private static final Font BODY=load("PlexSans-Medium.ttf"),ACCENT=load("PlexSans-SemiBold.ttf");
    private static Font load(String name){try(var in=FontAtlas.class.getResourceAsStream("/assets/freevisuals/fonts/"+name)){if(in==null)throw new IllegalStateException(name);return Font.createFont(Font.TRUETYPE_FONT,in);}catch(Exception e){throw new IllegalStateException("Bundled font missing: "+name,e);}}
    FontAtlas(int pixels){
        this(pixels,false);
    }
    FontAtlas(int pixels,boolean accent){
        font=(accent?ACCENT:BODY).deriveFont((float)pixels);
        var metrics=new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB).createGraphics();
        metrics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        metrics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        context=metrics.getFontRenderContext();var line=font.getLineMetrics("AgБру",context);ascent=line.getAscent();lineHeight=line.getHeight();metrics.dispose();
        newTexture();
    }
    private void newTexture(){
        texture=glGenTextures();textures.add(texture);glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,texture);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glPixelStorei(GL_UNPACK_ALIGNMENT,1);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
        glTexImage2D(GL_TEXTURE_2D,0,GL_R8,SIZE,SIZE,0,GL_RED,GL_UNSIGNED_BYTE,BufferUtils.createByteBuffer(SIZE*SIZE));
    }
    float advance(int codepoint){return advances.computeIfAbsent(codepoint,c->font.createGlyphVector(context,new String(Character.toChars(c))).getGlyphMetrics(0).getAdvanceX());}
    java.awt.Rectangle inkBounds(String text){return font.createGlyphVector(context,text).getPixelBounds(context,0,0);}
    Glyph glyph(int codepoint){return glyphs.computeIfAbsent(codepoint,this::rasterize);}
    private Glyph rasterize(int codepoint){
        GlyphVector vector=font.createGlyphVector(context,new String(Character.toChars(codepoint)));var b=vector.getPixelBounds(context,0,0);
        int pad=3,w=Math.max(1,b.width)+pad*2,h=Math.max(1,b.height)+pad*2;
        if(cursorX+w>=SIZE){cursorX=1;cursorY+=rowHeight+1;rowHeight=0;}
        if(cursorY+h>=SIZE){newTexture();cursorX=1;cursorY=1;rowHeight=0;}
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);g.setColor(Color.WHITE);
        g.drawGlyphVector(vector,pad-b.x,pad-b.y);g.dispose();
        ByteBuffer bytes=BufferUtils.createByteBuffer(w*h);for(int y=0;y<h;y++)for(int x=0;x<w;x++)bytes.put((byte)(image.getRGB(x,y)>>>24));bytes.flip();
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,texture);glPixelStorei(GL_UNPACK_ALIGNMENT,1);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
        glTexSubImage2D(GL_TEXTURE_2D,0,cursorX,cursorY,w,h,GL_RED,GL_UNSIGNED_BYTE,bytes);
        Glyph glyph=new Glyph(texture,cursorX,cursorY,w,h,b.x-pad,b.y-pad,advance(codepoint));cursorX+=w+1;rowHeight=Math.max(rowHeight,h);return glyph;
    }
    void close(){for(int id:textures)glDeleteTextures(id);}
}
