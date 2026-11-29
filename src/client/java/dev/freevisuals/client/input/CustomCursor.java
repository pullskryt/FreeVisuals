package dev.freevisuals.client.input;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.media.MusicService;
import dev.freevisuals.client.notifications.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.*;
import org.lwjgl.BufferUtils;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.UUID;
import javax.imageio.ImageIO;

/** A window-owned native pointer. Minecraft continues to hide it while the game captures the mouse. */
public final class CustomCursor {
 private static long cursor,window;private static String applied="",imageKey="";private static BufferedImage source;private static MusicService.Cover cover;
 public record Imported(String file,String name){}
 public static Path directory(){return FabricLoader.getInstance().getConfigDir().resolve("freevisuals/cursors");}
 public static Imported importImage(Path path)throws Exception{if(!Files.isRegularFile(path)||Files.size(path)>16*1024*1024)throw new IllegalArgumentException("Изображение максимум 16 МБ");BufferedImage image;try(var input=ImageIO.createImageInputStream(path.toFile())){var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IllegalArgumentException("Нужен PNG, JPG или GIF");var reader=readers.next();try{reader.setInput(input);int w=reader.getWidth(0),h=reader.getHeight(0);if(w>4096||h>4096||(long)w*h>16_777_216)throw new IllegalArgumentException("Изображение максимум 4096×4096");image=reader.read(0);}finally{reader.dispose();}}
  image=fit(image,128);Files.createDirectories(directory());String file=UUID.randomUUID()+".png";ImageIO.write(image,"png",directory().resolve(file).toFile());return new Imported(file,path.getFileName().toString());
 }
 public static BufferedImage builtin(int size,int accent){var image=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.scale(size/32d,size/32d);var arrow=new Polygon(new int[]{3,3,9,14,19,14,25},new int[]{2,27,21,30,27,18,18},7);g.setColor(new Color(15,19,28,240));g.setStroke(new BasicStroke(3.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawPolygon(arrow);g.setColor(new Color(accent|0xFF000000,true));g.fillPolygon(arrow);g.setColor(new Color(250,250,255,240));g.setStroke(new BasicStroke(1.1f));g.drawPolygon(arrow);g.dispose();return image;}
 public static BufferedImage fit(BufferedImage source,int size){var result=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);var g=result.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);double factor=Math.min(size/(double)source.getWidth(),size/(double)source.getHeight());int w=Math.max(1,(int)Math.round(source.getWidth()*factor)),h=Math.max(1,(int)Math.round(source.getHeight()*factor));g.drawImage(source,(size-w)/2,(size-h)/2,w,h,null);g.dispose();return result;}
 private static BufferedImage image(){var s=FreeVisualsClient.CONFIG;String key=s.cursorFile+"/"+s.accent();if(source!=null&&key.equals(imageKey))return source;imageKey=key;source=null;if(s.cursorFile.matches("[a-f0-9-]{36}\\.png"))try{source=ImageIO.read(directory().resolve(s.cursorFile).toFile());}catch(Exception ignored){}if(source==null)source=builtin(128,s.accent());return source;}
 public static MusicService.Cover preview(){var image=image();if(cover==null||!cover.id().equals("cursor/"+imageKey))cover=new MusicService.Cover("cursor/"+imageKey,image.getWidth(),image.getHeight(),image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth()));return cover;}
 public static void tick(Minecraft c){var s=FreeVisualsClient.CONFIG;if(s==null||c.getWindow()==null)return;long handle=c.getWindow().handle();String key=s.enabled("customCursor")+"/"+s.cursorFile+"/"+s.integer("cursorSize")+"/"+s.integer("cursorHotspotX")+"/"+s.integer("cursorHotspotY")+"/"+s.accent();if(handle==window&&key.equals(applied))return;close();window=handle;applied=key;if(!s.enabled("customCursor")){GLFW.glfwSetCursor(window,0);return;}
  try{int size=s.integer("cursorSize");var image=fit(image(),size);var pixels=BufferUtils.createByteBuffer(size*size*4);for(int y=0;y<size;y++)for(int x=0;x<size;x++){int argb=image.getRGB(x,y);pixels.put((byte)(argb>>16)).put((byte)(argb>>8)).put((byte)argb).put((byte)(argb>>>24));}pixels.flip();int hx=s.cursorFile.isBlank()?Math.round(size*3/32f):Math.round((size-1)*s.integer("cursorHotspotX")/100f),hy=s.cursorFile.isBlank()?Math.round(size*2/32f):Math.round((size-1)*s.integer("cursorHotspotY")/100f);try(var nativeImage=GLFWImage.malloc()){nativeImage.width(size).height(size).pixels(pixels);cursor=GLFW.glfwCreateCursor(nativeImage,hx,hy);}if(cursor==0)throw new IllegalStateException("ОС не создала курсор");GLFW.glfwSetCursor(window,cursor);
  }catch(Exception e){FreeVisualsClient.LOG.warn("Custom cursor: {}",e.getMessage());Notifications.post(NotificationFeed.Type.ERROR,NotificationFeed.Channel.SYSTEM,"Не удалось применить курсор","Попробуй другое изображение или размер");}
 }
 public static boolean apply(long target){var s=FreeVisualsClient.CONFIG;if(cursor==0||window!=target||s==null||!s.enabled("customCursor"))return false;GLFW.glfwSetCursor(target,cursor);return true;}
 public static void close(){long previous=cursor;cursor=0;if(window!=0&&previous!=0){GLFW.glfwSetCursor(window,0);var c=Minecraft.getInstance();if(c!=null&&c.getWindow()!=null&&c.getWindow().handle()==window)c.getWindow().selectCursor(com.mojang.blaze3d.platform.cursor.CursorType.DEFAULT);}if(previous!=0)GLFW.glfwDestroyCursor(previous);}
 private CustomCursor(){}
}
