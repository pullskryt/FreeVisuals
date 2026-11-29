package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import java.util.*;
import java.lang.reflect.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL33.*;
/** Only invoked by the explicit developer UI journey. Compare cached glyphs against their CPU raster. */
final class FontTextureAudit {
 static void check()throws Exception {try(var state=new dev.freevisuals.client.render.GlassRenderer.State()){
  Object renderer=FreeVisualsClient.RENDERER;var fonts=(Map<?,?>)field(renderer,"fonts");int checked=0;
  for(Object page:fonts.values()){Font font=(Font)field(page,"font");var context=(java.awt.font.FontRenderContext)field(page,"context");var glyphs=(Map<?,?>)field(page,"glyphs");var images=new HashMap<Integer,java.nio.ByteBuffer>();
   for(var entry:glyphs.entrySet()){int code=(Integer)entry.getKey();Object glyph=entry.getValue();int texture=value(glyph,"texture"),x=value(glyph,"x"),y=value(glyph,"y"),w=value(glyph,"w"),h=value(glyph,"h");var data=images.get(texture);if(data==null){glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,texture);if(glGetTexLevelParameteri(GL_TEXTURE_2D,0,GL_TEXTURE_WIDTH)!=1024)throw new AssertionError("Font texture resized: "+texture);data=BufferUtils.createByteBuffer(1024*1024);glGetTexImage(GL_TEXTURE_2D,0,GL_RED,GL_UNSIGNED_BYTE,data);images.put(texture,data);}
    var vector=font.createGlyphVector(context,new String(Character.toChars(code)));var bounds=vector.getPixelBounds(context,0,0);var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);g.setColor(Color.WHITE);g.drawGlyphVector(vector,3-bounds.x,3-bounds.y);g.dispose();
    for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++)if((data.get((y+yy)*1024+x+xx)&255)!=(image.getRGB(xx,yy)>>>24))throw new AssertionError("Corrupt font glyph U+"+Integer.toHexString(code)+" texture="+texture+" size="+font.getSize());checked++;
   }
  }FreeVisualsClient.LOG.info("FONT_TEXTURE_AUDIT_OK {} cached glyphs",checked);
 }}
 private static Object field(Object object,String name)throws Exception {var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
 private static int value(Object object,String name)throws Exception{var m=object.getClass().getDeclaredMethod(name);m.setAccessible(true);return (Integer)m.invoke(object);}
}
