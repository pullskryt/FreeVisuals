package dev.freevisuals.client.config;

import java.util.*;

/** One card per feature. Child options are visible only in its RMB panel. */
public final class Modules {
    public record Module(String key,int icon,List<String> children){
        public Option root(){return Catalog.find(key);}
        public List<Option> options(){var keys=new ArrayList<String>();if(root().kind()!=Option.Kind.TOGGLE)keys.add(key);keys.addAll(children);return keys.stream().map(Catalog::find).toList();}
    }
    public record Section(String title,List<Module> modules){}
    private static Module m(String key,int icon,String... children){return new Module(key,icon,List.of(children));}
    public static List<Section> forPage(String page){return switch(page){
        case "effects"->List.of(
            new Section("КОСМЕТИКА",List.of(m("cosmeticWind",8,"windStrength"),m("cosmeticPet",12,"livePet","petSounds","petVolume","petType","petSize","petDistance","petSide","petHeight","petColor","petAccent","petFaceColor","petMotion","petExpressions","petFace"),m("cosmeticWings",8,"wingsStyle","wingsAccent","wingsColor","wingsSecondary","wingsSize","wingsMotion","wingsOpacity","wingsGlow"),m("cosmeticMantle",9,"mantleStyle","mantleColor","mantleAccent","mantleTrim","mantleLength","mantleMotion","mantleCollision"),m("cosmeticHeadpiece",10,"headpieceStyle","headpieceColor","headpieceAccent","headpieceSize","headpieceOffset","headpieceMotion"),m("chinaHat",11,"hatRadius","hatHeight","hatOpacity","hatAccent","hatColor","hatOutline"))),
            new Section("МИР И ОКРУЖЕНИЕ",List.of(m("fullbright",0,"brightness"),m("timeChanger",0,"worldTime"),m("weatherChanger",0,"weather"),m("customWorld",4,"worldColor","worldTint","skyTint","fogTint"),m("worldParticles",0,"particleDensity","particleRadius"),m("chunkAnimator",5,"chunkDuration","chunkHeight"),m("itemPhysics",5,"itemSpin"))),
            new Section("КАМЕРА И ЭФФЕКТЫ",List.of(m("aspectRatio",2,"aspectPreset","aspectCustom"),m("motionBlurEnabled",1,"motionBlur"),m("colorCorrection",4,"saturation"),m("noHurtCam",1),m("itemTint",4,"itemTintColor","itemTintStrength","itemTintOpacity","itemTintHand","itemTintGui","itemTintGround"),m("customHand",2,"viewModel","handX","handY","handZ","handPitch","handYaw","handRoll"),m("swordSwing",2,"swordStyle","swordStrength","swordTempo","sidewaysAngle"),m("hitParticles",0,"hitParticleType","hitParticleCount"),m("hitColor",4,"hitColorTint"),m("hitEffects",0,"hitEffectStyle","hitEffectSize","hitEffectLife"),m("killEffects",0,"killEffectStyle","killEffectSize","killEffectLife"),m("jumpCircles",0,"jumpStyle","jumpSize","jumpLife"),m("trails",0,"trailLife","trailWidth"),m("effectSounds",3,"soundPack","hitSound","killSound","effectVolume","effectPitch"))));
        case "helpers"->List.of(new Section("ПРИЦЕЛ И КАМЕРА",List.of(m("uncappedFps",5),m("crosshair",1,"crosshairShape","crosshairSize","crosshairThickness","crosshairGap","crosshairColor","crosshairOutline"),m("hitboxes",2),m("freelook",1,"freelookSensitivity","freelookView"),m("zoom",1,"zoomMode","zoomFactor","zoomDuration","zoomSensitivity"))));
        case "interface"->List.of(new Section("ЭЛЕМЕНТЫ HUD",List.of(m("watermark",2,"logo","fps","ping","timer","watermarkMode"),m("keystrokes",3),m("coordinates",1),m("armor",2),m("potions",0),m("targetHud",1,"targetRange"),m("keybindHud",3),m("worldMusicText",3,"worldMusicDistance","worldMusicVertical","worldMusicSize","worldMusicWidth","worldMusicAccent","worldMusicColor","worldMusicOpacity","worldMusicGlow"),m("musicPlayer",3,"onlineLyrics"),m("miniModel",2,"modelShowHit","modelHitMarker","modelBackground","modelTitle","modelCaption","modelPartCaption","modelHitColor","modelHitDuration","modelYaw"),m("miniInventory",2,"inventoryHudTitle"),m("visualInventory",2,"inventorySlotAnimation","inventorySlotMotionBlur"),m("visualHotbar",2,"slotAnimation","slotMotionBlur"),m("hudScale",2))));
        case "theme"->List.of(new Section("ПОВЕРХНОСТИ И ЦВЕТ",List.of(m("voiceChatStyle",3),m("discordPresence",3),m("customFrontMenu",8,"menuIntro"),m("uiStyle",5,"menuScale","glassBlur","refraction","radius"),m("customAccent",4,"accentColor","accent"),m("glow",0))),new Section("ОТКЛИК",List.of(m("animations",0),m("magnetic",1))));
        default->List.of();
    };}
    private Modules(){}
}
