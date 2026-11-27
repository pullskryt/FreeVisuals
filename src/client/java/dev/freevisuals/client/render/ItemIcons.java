package dev.freevisuals.client.render;

import dev.freevisuals.client.media.MusicService;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import javax.imageio.ImageIO;
import java.util.*;

/** Real item sprites from the active resource pack; cache is invalidated on F3+T. */
public final class ItemIcons {
    private static volatile int generation;
    private static int cachedGeneration=-1;
    private static final Map<String,Optional<MusicService.Cover>> icons=new HashMap<>();
    public static void invalidate(){generation++;}
    public static int generation(){return generation;}
    public static MusicService.Cover get(ItemStack stack){
        if(stack.isEmpty())return null;
        if(cachedGeneration!=generation){icons.clear();cachedGeneration=generation;}
        Identifier id=BuiltInRegistries.ITEM.getKey(stack.getItem());var dye=stack.get(DataComponents.DYED_COLOR);int color=dye==null?(id.getPath().startsWith("leather_")?0xA06540:0xFFFFFF):dye.rgb();String key=id+":"+color;
        return icons.computeIfAbsent(key,k->load(id,key,color)).orElse(null);
    }
    private static Optional<MusicService.Cover> load(Identifier id,String key,int tint){
        try{
            var resources=Minecraft.getInstance().getResourceManager();Identifier texture=Identifier.fromNamespaceAndPath(id.getNamespace(),"textures/item/"+id.getPath()+".png");
            var resource=resources.getResource(texture);if(resource.isEmpty())return Optional.empty();
            java.awt.image.BufferedImage image;try(var stream=resource.get().open()){image=ImageIO.read(stream);}if(image==null)return Optional.empty();
            int w=image.getWidth(),h=Math.min(w,image.getHeight());if(w>1024||h>1024)return Optional.empty();int[] pixels=image.getRGB(0,0,w,h,null,0,w);
            if(tint!=0xFFFFFF)for(int i=0;i<pixels.length;i++){int c=pixels[i];pixels[i]=(c&0xFF000000)|(((c>>16)&255)*((tint>>16)&255)/255<<16)|(((c>>8)&255)*((tint>>8)&255)/255<<8)|((c&255)*(tint&255)/255);}
            return Optional.of(new MusicService.Cover(key,w,h,pixels));
        }catch(Exception e){return Optional.empty();}
    }
    private ItemIcons(){}
}
