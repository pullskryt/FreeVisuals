package dev.freevisuals.client.render;
import dev.freevisuals.client.StreamerMode;
import dev.freevisuals.client.media.MusicService;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import java.awt.image.*;
public final class PasswordBlur {
 private static final java.util.Map<String,MusicService.Cover> CACHE=new java.util.LinkedHashMap<>();private static long revision;
 public static boolean draw(GuiGraphics g,Font font,FormattedCharSequence text,int x,int y,int color,boolean shadow,String full,int offset,int part){
 int secret=StreamerMode.passwordStart(full);if(secret<0)return false;StringBuilder plain=new StringBuilder();text.accept((i,style,cp)->{plain.appendCodePoint(cp);return true;});String value=plain.toString();int prefix=Math.clamp(secret-offset,0,value.length());
 if(prefix==value.length())return false;String start=value.substring(0,prefix),password=value.substring(prefix);if(!start.isEmpty())g.drawString(font,start,x,y,color,shadow);int width=Math.max(1,font.width(password)),xx=x+font.width(start);
 MusicService.Cover cover=raster(password);
 var bitmap=cover;GuiStyles.hudRegion(g,part==0?"password_blur_left":"password_blur_right",xx-8,y-11,width+16,32,0,0,r->r.coverRect(bitmap,xx-8,y-11,width+16,32,0));return true;
 }
 static MusicService.Cover raster(String password){
  MusicService.Cover cover=CACHE.get(password);if(cover!=null)return cover;
  java.awt.Font font=new java.awt.Font("SansSerif",java.awt.Font.BOLD,29);
  BufferedImage measure=new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB);var probe=measure.createGraphics();probe.setFont(font);int inkWidth=Math.max(1,probe.getFontMetrics().stringWidth(password));probe.dispose();
  int w=Math.clamp(inkWidth+96,112,2048),h=104;
  BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();
  g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);g.setFont(font);g.setColor(new java.awt.Color(240,226,255));
  float fit=Math.min(1,(w-96)/(float)inkWidth);g.translate(48,0);g.scale(fit,1);g.drawString(password,0,65);g.dispose();
  // Three separable Gaussian passes: effective sigma ~17 source pixels, ~5 GUI pixels.
  // Zero-filled edges never restore sharp original glyphs at the image boundary.
  int radius=24,length=radius*2+1;float[] kernel=new float[length];float sum=0;
  for(int i=-radius;i<=radius;i++){float v=(float)Math.exp(-(i*i)/200.0);kernel[i+radius]=v;sum+=v;}
  for(int i=0;i<length;i++)kernel[i]/=sum;
  var horizontal=new ConvolveOp(new Kernel(length,1,kernel),ConvolveOp.EDGE_ZERO_FILL,null);
  var vertical=new ConvolveOp(new Kernel(1,length,kernel),ConvolveOp.EDGE_ZERO_FILL,null);
  for(int pass=0;pass<3;pass++)image=vertical.filter(horizontal.filter(image,null),null);
  cover=new MusicService.Cover("private-blur-"+(++revision),w,h,image.getRGB(0,0,w,h,null,0,w));
  if(CACHE.size()>4)CACHE.clear();CACHE.put(password,cover);return cover;
 }
 private PasswordBlur(){}
}
