package dev.freevisuals.client.config;

/** Normalized anchor points keep right/bottom aligned widgets anchored after a resize. */
public record HudPlacement(double x,double y,double scale,double anchorX,double anchorY) {
    public record Rect(float x,float y,float w,float h) {
        public boolean contains(double px,double py){return px>=x&&px<=x+w&&py>=y&&py<=y+h;}
    }
    public HudPlacement {
        x=finite(x,.02,0,1);y=finite(y,.025,0,1);scale=finite(scale,1,.4,2.5);
        anchorX=anchor(anchorX);anchorY=anchor(anchorY);
    }
    private static double finite(double v,double fallback,double lo,double hi){return Double.isFinite(v)?Math.max(lo,Math.min(hi,v)):fallback;}
    private static double anchor(double v){return v==.5?.5:v>=.75?1:0;}
    public Rect resolve(float viewportW,float viewportH,float width,float height){
        float w=Math.min(width,viewportW),h=Math.min(height,viewportH);
        return new Rect((float)Math.max(0,Math.min(viewportW-w,x*viewportW-anchorX*w)),(float)Math.max(0,Math.min(viewportH-h,y*viewportH-anchorY*h)),w,h);
    }
    public HudPlacement moved(double left,double top,double width,double height,double viewportW,double viewportH,boolean snap){
        double margin=10,threshold=9,ax=snap?0:anchorX,ay=snap?0:anchorY;
        left=Math.max(0,Math.min(viewportW-width,left));top=Math.max(0,Math.min(viewportH-height,top));
        if(snap){
            if(Math.abs(left-margin)<threshold)left=margin;
            else if(Math.abs(viewportW-width-left-margin)<threshold){ax=1;left=viewportW-margin;}
            else if(Math.abs(left+width/2-viewportW/2)<threshold){ax=.5;left=viewportW/2;}
            if(Math.abs(top-margin)<threshold)top=margin;
            else if(Math.abs(viewportH-height-top-margin)<threshold){ay=1;top=viewportH-margin;}
            else if(Math.abs(top+height/2-viewportH/2)<threshold){ay=.5;top=viewportH/2;}
        }else{left+=ax*width;top+=ay*height;}
        return new HudPlacement(left/Math.max(1,viewportW),top/Math.max(1,viewportH),scale,ax,ay);
    }
    public HudPlacement withScale(double value){return new HudPlacement(x,y,value,anchorX,anchorY);}
}
