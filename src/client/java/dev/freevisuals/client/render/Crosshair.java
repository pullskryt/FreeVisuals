package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;

public final class Crosshair {
    public static void draw(GlassRenderer r,float x,float y){draw(r,x,y,null);}
    public static void draw(GlassRenderer r,float x,float y,Integer previewColor){
        var s=FreeVisualsClient.CONFIG;float length=(float)s.value("crosshairSize")/2,gap=(float)s.value("crosshairGap")/2,t=(float)s.value("crosshairThickness");
        int color=switch(s.integer("crosshairColor")){case 1->0xFFF8F8FF;case 2->0xFF89FFAA;case 3->0xFF8FDFFF;default->0xFF000000|s.accent();};
        color=previewColor==null?HitMarker.color(color):previewColor;
        for(int pass=s.enabled("crosshairOutline")?0:1;pass<2;pass++){
            float thick=t+(pass==0?1.8f:0);int tint=pass==0?0xD9000000:color;
            switch(s.integer("crosshairShape")){
                case 0->{r.line(x-gap-length,y,x-gap,y,thick,tint);r.line(x+gap,y,x+gap+length,y,thick,tint);r.line(x,y-gap-length,x,y-gap,thick,tint);r.line(x,y+gap,x,y+gap+length,thick,tint);}
                case 1->r.solid(x-thick/2,y-thick/2,thick,thick,thick/2,tint);
                default->{float diameter=length*2+(pass==0?1.8f:0);r.solid(x-diameter/2,y-diameter/2,diameter,diameter,diameter/2,tint,thick);}
            }
        }
    }
    private Crosshair(){}
}
