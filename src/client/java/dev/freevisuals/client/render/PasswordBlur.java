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
 var bitmap=cover;GuiStyles.hudRegion(g,part==0?"password_blur_left":"password_blur_right",xx-2,y-3,width+4,16,0,0,r->r.coverRect(bitmap,xx-2,y-3,width+4,16,0));return true;
 }
 static MusicService.Cover raster(String password){MusicService.Cover cover=CACHE.get(password);if(cover==null){int w=Math.max(24,password.length()*20+24),h=56;BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);var graphics=image.createGraphics();graphics.setFont(new java.awt.Font("SansSerif",java.awt.Font.BOLD,29));graphics.setColor(new java.awt.Color(240,226,255));graphics.drawString(password,12,36);graphics.dispose();float[] kernel=new float[169];float sum=0;for(int iy=-6;iy<=6;iy++)for(int ix=-6;ix<=6;ix++){float k=(float)Math.exp(-(ix*ix+iy*iy)/19.0);kernel[(iy+6)*13+ix+6]=k;sum+=k;}for(int i=0;i<kernel.length;i++)kernel[i]/=sum;BufferedImage blurred=new ConvolveOp(new Kernel(13,13,kernel),ConvolveOp.EDGE_NO_OP,null).filter(image,null);cover=new MusicService.Cover("private-blur-"+(++revision),w,h,blurred.getRGB(0,0,w,h,null,0,w));if(CACHE.size()>4)CACHE.clear();CACHE.put(password,cover);}return cover;}
 private PasswordBlur(){}
}
