package dev.freevisuals.client;

import java.util.Set;

/** This is a build identity, never a user setting or a shared preset option. */
public final class Edition {
    public static final boolean LEGIT = false;
    public static final Set<String> EXCLUDED=Set.of("freecam","freelook","pearlBind","autoSprint","autoRespawn","auctionWatch","fakePlayer","targetEsp","targetHud","nearHud","hitboxes","trajectories","fullbright","weatherChanger","timeChanger","customWorld","fireReduction","armorTransparency","noHurtCam","hitColor");
    public static boolean allowed(String key){return !LEGIT||!EXCLUDED.contains(key);}
    public static String name(){return LEGIT?"FreeVisuals Legit":"FreeVisuals Standard";}
    private Edition(){}
}
