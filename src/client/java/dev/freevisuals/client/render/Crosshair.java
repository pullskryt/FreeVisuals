package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;

public final class Crosshair {
    public static void draw(GlassRenderer r,float x,float y){
        var c=Minecraft.getInstance();float charge=-1;
        if(c.player!=null&&!c.player.isSpectator()&&(c.player.getMainHandItem().is(ItemTags.SWORDS)||c.player.getMainHandItem().is(ItemTags.AXES)))charge=c.player.getAttackStrengthScale(c.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        draw(r,x,y,null,charge);
    }
    public static void preview(GlassRenderer r,float x,float y,float charge){draw(r,x,y,null,charge);}
    public static void draw(GlassRenderer r,float x,float y,Integer previewColor){draw(r,x,y,previewColor,-1);}
    private static void draw(GlassRenderer r,float x,float y,Integer previewColor,float charge){
        var s=FreeVisualsClient.CONFIG;float length=(float)s.value("crosshairSize")/2,gap=(float)s.value("crosshairGap")/2,t=(float)s.value("crosshairThickness");
        int color=switch(s.integer("crosshairColor")){case 1->0xFFF8F8FF;case 2->0xFF89FFAA;case 3->0xFF8FDFFF;default->0xFF000000|s.accent();};
        color=previewColor==null?HitMarker.color(color):previewColor;
        boolean weapon=charge>=0&&s.enabled("crosshair"),ready=weapon&&charge>=1;
        if(ready&&s.enabled("crosshairReady"))color=0xFF89FFAA;
        for(int pass=s.enabled("crosshairOutline")?0:1;pass<2;pass++){
            float thick=t+(pass==0?1.8f:0);int tint=pass==0?0xD9000000:color;
            switch(s.integer("crosshairShape")){
                case 0->{r.line(x-gap-length,y,x-gap,y,thick,tint);r.line(x+gap,y,x+gap+length,y,thick,tint);r.line(x,y-gap-length,x,y-gap,thick,tint);r.line(x,y+gap,x,y+gap+length,thick,tint);}
                case 1->r.solid(x-thick/2,y-thick/2,thick,thick,thick/2,tint);
                default->{float diameter=length*2+(pass==0?1.8f:0);r.solid(x-diameter/2,y-diameter/2,diameter,diameter,diameter/2,tint,thick);}
            }
        }
        if(weapon&&s.enabled("crosshairCooldown")){
            float width=Math.max(18,2*(length+gap)),bottom=s.integer("crosshairShape")==0?gap+length:s.integer("crosshairShape")==1?t/2:length;
            float left=x-width/2,top=y+bottom+5,fill=width*Math.clamp(charge,0,1);
            r.solid(left-1,top-1,width+2,4,2,0x99000000);
            r.solid(left,top,width,2,1,0x665F6575);
            if(fill>0)r.solid(left,top,fill,2,Math.min(1,fill/2),ready&&s.enabled("crosshairReady")?0xFF89FFAA:color);
        }
    }
    private Crosshair(){}
}
