package dev.freevisuals.client.ui;
import dev.freevisuals.client.config.HudPlacement;
/** Pure overlap rule shared by the drag affordance and its regression tests. */
public final class HudPanelVisibility {
 public static boolean overlaps(HudPlacement.Rect a,HudPlacement.Rect b){return a!=null&&b!=null&&a.x()<b.x()+b.w()&&a.x()+a.w()>b.x()&&a.y()<b.y()+b.h()&&a.y()+a.h()>b.y();}
 public static float target(boolean draggingOverlap,boolean hoveringBehind,boolean forcePanel){return forcePanel?1:draggingOverlap?0:hoveringBehind?.03f:1;}
 private HudPanelVisibility(){}
}
