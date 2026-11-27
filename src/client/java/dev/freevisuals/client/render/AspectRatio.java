package dev.freevisuals.client.render;

public final class AspectRatio {
    public static float ratio(int mode,double custom){return switch(mode){case 0->4f/3;case 1->16f/10;case 2->1;case 3->16f/9;default->(float)Math.clamp(custom,.5,3.2);};}
    private AspectRatio(){}
}
