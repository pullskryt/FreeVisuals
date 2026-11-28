package dev.freevisuals.client.media;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.GlassRenderer;
import net.minecraft.client.Minecraft;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.jcodec.api.FrameGrab;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.*;
import org.jcodec.scale.ColorUtil;
import static org.lwjgl.opengl.GL33.*;

/** Bounded, offline media playback. Decode off-thread, upload the latest frame on the render thread. */
public final class LocalMedia {
 private static Player hud,edit;private static String current="",status="Выбери локальный файл";private static long editUntil;
 public static String status(){return hud==null?status:hud.status;}
 public static boolean supported(Path p){return p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".+\\.(png|jpe?g|gif|mp4)");}
 public static void validate(Path p)throws java.io.IOException{if(!Files.isRegularFile(p)||!supported(p))throw new java.io.IOException("Нужен PNG/JPG/GIF/MP4 (H.264)");if(Files.size(p)>128L*1024*1024)throw new java.io.IOException("Максимум 128 МБ");}
 public static void open(Path p,boolean overlay)throws java.io.IOException{validate(p);if(overlay){if(edit!=null)edit.close();edit=new Player(p,true);editUntil=System.nanoTime()+3_000_000_000L;}else{clearHud();hud=new Player(p,false);current=p.toString();}}
 public static void clearHud(){if(hud!=null)hud.close();hud=null;current="";}
 public static void tick(Minecraft c){var s=FreeVisualsClient.CONFIG;if(s.enabled("mediaHud")&&!s.mediaFile.isBlank()&&!s.mediaFile.equals(current)){current=s.mediaFile;try{open(Path.of(current),false);}catch(Exception e){status=e.getMessage();}}
  if(hud!=null)hud.paused=!(c.screen instanceof dev.freevisuals.client.ui.FeatureSettingsScreen)&&(c.level==null||c.options.hideGui||!s.enabled("mediaHud"));
  if(edit!=null&&System.nanoTime()>editUntil){edit.close();edit=null;}
 }
 public static void randomEdit(){String folder=FreeVisualsClient.CONFIG.skullFolder;if(folder.isBlank())return;try(var stream=Files.list(Path.of(folder))){var files=stream.filter(Files::isRegularFile).filter(LocalMedia::supported).limit(256).toList();if(!files.isEmpty())open(files.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(files.size())),true);}catch(Exception e){FreeVisualsClient.LOG.warn("Cannot open kill edit: {}",e.getMessage());}}
 public static float aspect(){return hud==null?16f/9:hud.aspect;}
 public static boolean drawHud(GlassRenderer r,float x,float y,float w,float h){return hud!=null&&hud.draw(r,x,y,w,h);}
 public static boolean drawEdit(GlassRenderer r,float x,float y,float w,float h){return edit!=null&&edit.draw(r,x,y,w,h);}
 public static void close(){clearHud();if(edit!=null)edit.close();edit=null;}
 public record Frame(int width,int height,byte[] rgba){}
 public static Frame frame(BufferedImage image){int sw=image.getWidth(),sh=image.getHeight();if(sw<1||sh<1||sw>8192||sh>8192||(long)sw*sh>16_777_216)throw new IllegalArgumentException("Изображение слишком большое");float scale=Math.min(1,Math.min(640f/sw,360f/sh));int w=Math.max(1,Math.round(sw*scale)),h=Math.max(1,Math.round(sh*scale));byte[] rgba=new byte[w*h*4];for(int y=0;y<h;y++)for(int x=0;x<w;x++){int color=image.getRGB(x*sw/w,y*sh/h),i=(y*w+x)*4;rgba[i]=(byte)(color>>16);rgba[i+1]=(byte)(color>>8);rgba[i+2]=(byte)color;rgba[i+3]=(byte)(color>>>24);}return new Frame(w,h,rgba);}
 public static BufferedImage rgb(Picture picture){var source=picture.cropped();int w=source.getWidth(),h=source.getHeight();if(w>1920||h>1080)throw new IllegalArgumentException("Видео максимум 1920 × 1080");Picture rgb=Picture.create(w,h,ColorSpace.RGB);var transform=ColorUtil.getTransform(source.getColor(),ColorSpace.RGB);if(transform==null)throw new IllegalArgumentException("Неподдерживаемое цветовое пространство");transform.transform(source,rgb);byte[] b=rgb.getPlaneData(0);BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=(y*w+x)*3;out.setRGB(x,y,((b[i]+128)<<16)|((b[i+1]+128)<<8)|(b[i+2]+128));}return out;}
 private static final class Player implements AutoCloseable {
  volatile boolean running=true,paused;volatile Frame pending;volatile float aspect=16f/9;volatile String status="Загрузка…";final Thread worker;final boolean randomStart;int texture;boolean ready;
  Player(Path p,boolean randomStart){this.randomStart=randomStart;worker=new Thread(()->decode(p),"FreeVisuals local media");worker.setDaemon(true);worker.start();}
  void publish(BufferedImage image){var f=frame(image);aspect=f.width/(float)f.height;pending=f;status="Локальное медиа · готово";}
  void waitMs(long ms)throws InterruptedException{Thread.sleep(Math.clamp(ms,10,1000));while(running&&paused)Thread.sleep(100);}
  void decode(Path p){try{if(p.toString().toLowerCase(Locale.ROOT).endsWith(".mp4")){do{try(var channel=NIOUtils.readableChannel(p.toFile())){var grab=FrameGrab.createFrameGrab(channel);if(randomStart){double duration=grab.getVideoTrack().getMeta().getTotalDuration();if(duration>3)grab.seekToSecondPrecise(java.util.concurrent.ThreadLocalRandom.current().nextDouble(duration-3));}var size=grab.getVideoTrack().getMeta().getVideoCodecMeta().getSize();if(size.getWidth()>1920||size.getHeight()>1080)throw new IllegalArgumentException("Видео максимум 1920 × 1080");org.jcodec.api.PictureWithMetadata f;int count=0;while(running&&(f=grab.getNativeFrameWithMetadata())!=null){if(count++%2==0)publish(rgb(f.getPicture()));waitMs(Math.round(f.getDuration()*1000));}if(count==0)throw new IllegalArgumentException("Нет видеокадров");}}while(running);}
   else try(var input=ImageIO.createImageInputStream(p.toFile())){var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IllegalArgumentException("Формат изображения не поддерживается");var reader=readers.next();try{reader.setInput(input);int w=reader.getWidth(0),h=reader.getHeight(0);if(w>8192||h>8192||(long)w*h>16_777_216)throw new IllegalArgumentException("Изображение слишком большое");boolean gif=reader.getFormatName().equalsIgnoreCase("gif");if(!gif){publish(reader.read(0));return;}int count=reader.getNumImages(true);if(count>2000)throw new IllegalArgumentException("В GIF больше 2000 кадров");BufferedImage canvas=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);do{var g=canvas.createGraphics();g.setComposite(java.awt.AlphaComposite.Clear);g.fillRect(0,0,w,h);g.dispose();for(int i=0;i<count&&running;i++){var metadata=reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");int left=attribute(metadata,"ImageDescriptor","imageLeftPosition",0),top=attribute(metadata,"ImageDescriptor","imageTopPosition",0);var image=reader.read(i);var paint=canvas.createGraphics();paint.drawImage(image,left,top,null);paint.dispose();publish(canvas);waitMs(Math.max(20,attribute(metadata,"GraphicControlExtension","delayTime",10)*10L));String disposal=textAttribute(metadata,"GraphicControlExtension","disposalMethod","");if(disposal.equals("restoreToBackgroundColor")){paint=canvas.createGraphics();paint.setComposite(java.awt.AlphaComposite.Clear);paint.fillRect(left,top,image.getWidth(),image.getHeight());paint.dispose();}}}while(running);}finally{reader.dispose();}}
  }catch(InterruptedException ignored){}catch(Exception e){status="Не удалось прочитать: "+e.getMessage();FreeVisualsClient.LOG.warn("Local media: {}",e.getMessage());}}
  boolean draw(GlassRenderer r,float x,float y,float w,float h){Frame f=pending;if(f!=null){pending=null;if(texture==0){texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);}glBindTexture(GL_TEXTURE_2D,texture);glPixelStorei(GL_UNPACK_ALIGNMENT,1);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);var buffer=org.lwjgl.BufferUtils.createByteBuffer(f.rgba.length);buffer.put(f.rgba).flip();glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,f.width,f.height,0,GL_RGBA,GL_UNSIGNED_BYTE,buffer);ready=true;}if(!ready)return false;float aw=Math.min(w,h*aspect),ah=aw/aspect;r.imageTexture(texture,x+(w-aw)/2,y+(h-ah)/2,aw,ah,8);return true;}
  public void close(){running=false;worker.interrupt();pending=null;int old=texture;texture=0;if(old!=0){var c=Minecraft.getInstance();if(c==null)glDeleteTextures(old);else c.execute(()->glDeleteTextures(old));}}
 }
 private static int attribute(org.w3c.dom.Node node,String tag,String key,int fallback){try{return Integer.parseInt(textAttribute(node,tag,key,""));}catch(Exception e){return fallback;}}
 private static String textAttribute(org.w3c.dom.Node node,String tag,String key,String fallback){if(node.getNodeName().equals(tag)&&node.getAttributes().getNamedItem(key)!=null)return node.getAttributes().getNamedItem(key).getNodeValue();for(var child=node.getFirstChild();child!=null;child=child.getNextSibling()){String value=textAttribute(child,tag,key,fallback);if(!value.equals(fallback))return value;}return fallback;}
 private LocalMedia(){}
}
