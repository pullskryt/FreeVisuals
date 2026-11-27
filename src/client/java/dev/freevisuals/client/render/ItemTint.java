package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.world.item.ItemDisplayContext;

public final class ItemTint {
    public record Tint(float red,float green,float blue,float alpha){}
    public static final ThreadLocal<Tint> CURRENT=new ThreadLocal<>();
    public static Tint sample(int rgb,double strength,double opacity){
        float amount=(float)Math.clamp(strength/100,0,1);
        return new Tint(1+(((rgb>>16)&255)/255f-1)*amount,1+(((rgb>>8)&255)/255f-1)*amount,1+((rgb&255)/255f-1)*amount,(float)Math.clamp(opacity/100,0,1));
    }
    public static Tint forContext(ItemDisplayContext context){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("itemTint"))return null;
        boolean show=switch(context){
            case FIRST_PERSON_LEFT_HAND,FIRST_PERSON_RIGHT_HAND,THIRD_PERSON_LEFT_HAND,THIRD_PERSON_RIGHT_HAND->s.enabled("itemTintHand");
            case GUI->s.enabled("itemTintGui");
            case GROUND->s.enabled("itemTintGround");
            default->false;
        };
        return show?sample(s.integer("itemTintColor"),s.value("itemTintStrength"),s.value("itemTintOpacity")):null;
    }
    public static long guiSignature(){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("itemTint")||!s.enabled("itemTintGui"))return 0;
        return 1L<<40|(long)s.integer("itemTintColor")<<14|(long)s.integer("itemTintStrength")<<7|s.integer("itemTintOpacity");
    }
    private ItemTint(){}
}
