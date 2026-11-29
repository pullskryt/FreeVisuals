package dev.freevisuals.client.render;

public final class Icons {
    public static void wings(GlassRenderer r,float x,float y,float size,int color){
        float s=size/28;for(int side:new int[]{-1,1})for(int i=0;i<3;i++){float start=x+14*s+side*(1+i*.5f)*s,end=x+14*s+side*(13-i*2.6f)*s;float top=y+(1+i*4)*s,bottom=y+(15-i*1.1f)*s;r.line(start,bottom,end,top,1.35f*s,color);r.line(end,top,end-side*3*s,top+6*s,1.1f*s,color);}
        if(dev.freevisuals.client.Edition.LEGIT)r.line(x+2*s,y+17*s,x+26*s,y-1*s,2.2f*s,color);
    }
    public static void draw(GlassRenderer r,int type,float x,float y,int color){
        if(type==4||type==6)y-=1;
        switch(type){
            case 12->{r.solid(x+1,y+5,15,11,4,color,1);r.line(x+2,y+6,x+2,y+1,1,color);r.line(x+2,y+1,x+6,y+5,1,color);r.line(x+11,y+5,x+15,y+1,1,color);r.line(x+15,y+1,x+15,y+7,1,color);r.solid(x+5,y+9,1.8f,2.4f,1,color);r.solid(x+11,y+9,1.8f,2.4f,1,color);r.line(x+7,y+13,x+10,y+13,1,color);}
            case 8->wings(r,x-1,y+3,18,color);
            case 9->{r.line(x+5,y+1,x+11,y+1,1.2f,color);r.line(x+5,y+1,x+1,y+15,1.2f,color);r.line(x+11,y+1,x+15,y+15,1.2f,color);for(int i=0;i<4;i++){float a=x+1+i*3.5f;r.line(a,y+15,a+1.75f,y+13.5f,1,color);r.line(a+1.75f,y+13.5f,a+3.5f,y+15,1,color);}r.line(x+8,y+3,x+8,y+12,.8f,color);}
            case 10->{r.solid(x,y+4,17,7,4,color,1.2f);r.line(x+13,y,x+13,y+5,1,color);r.line(x+10.5f,y+2.5f,x+15.5f,y+2.5f,1,color);}
            case 11->{r.line(x+8,y+3,x,y+12,1.1f,color);r.line(x+8,y+3,x+16,y+12,1.1f,color);for(int i=0;i<16;i++){double a=i*Math.PI*2/16,b=(i+1)*Math.PI*2/16;r.line(x+8+(float)Math.cos(a)*8,y+12+(float)Math.sin(a)*2,x+8+(float)Math.cos(b)*8,y+12+(float)Math.sin(b)*2,1,color);}}
            case 0->{r.line(x+8,y,x+8,y+16,1.2f,color);r.line(x,y+8,x+16,y+8,1.2f,color);r.line(x+3,y+3,x+13,y+13,.9f,color);r.line(x+13,y+3,x+3,y+13,.9f,color);}
            case 1->{for(int i=0;i<16;i++){double a=i*Math.PI*2/16,b=(i+1)*Math.PI*2/16;r.line(x+8+(float)Math.cos(a)*8,y+8+(float)Math.sin(a)*4,x+8+(float)Math.cos(b)*8,y+8+(float)Math.sin(b)*4,1,color);}r.solid(x+5,y+5,6,6,3,color,1);}
            case 2->{r.solid(x,y+1,17,14,3,color,1);r.line(x,y+5,x+17,y+5,1,color);r.line(x+6,y+5,x+6,y+15,1,color);}
            case 3->{r.solid(x,y+2,18,12,3,color,1);for(int row=0;row<2;row++)for(int col=0;col<4;col++)r.solid(x+3+col*3.3f,y+5+row*3,1.3f,1.3f,.3f,color);r.line(x+5,y+12,x+12,y+12,1,color);}
            case 4->{r.solid(x+1,y+1,16,16,8,color,1);r.solid(x+5,y+4,2,2,1,color);r.solid(x+10,y+5,2,2,1,color);r.solid(x+12,y+10,2,2,1,color);}
            case 5->{for(int dy:new int[]{0,5}){r.line(x+8,y+dy,x+17,y+5+dy,1,color);r.line(x+17,y+5+dy,x+8,y+10+dy,1,color);r.line(x+8,y+10+dy,x,y+5+dy,1,color);r.line(x,y+5+dy,x+8,y+dy,1,color);}}
            case 6->{r.solid(x+1,y+1,15,16,3,color,1);r.solid(x+5,y+1,7,6,1,color,1);r.solid(x+5,y+11,7,5,1,color,1);}
            default->{r.line(x+3,y+3,x+13,y+13,1.3f,color);r.line(x+13,y+3,x+3,y+13,1.3f,color);}
        }
    }
    private Icons(){}
}
