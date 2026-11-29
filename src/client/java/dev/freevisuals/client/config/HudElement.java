package dev.freevisuals.client.config;

public enum HudElement {
    MEDIA("mediaHud","Фото / видео"), WATERMARK("watermark","Ватермарка"), KEYSTROKES("keystrokes","Клавиши"),
    COORDINATES("coordinates","Координаты"), ARMOR("armor","Броня"),
    POTIONS("potions","Эффекты"), KEYBINDS("keybindHud","Кейбинды"), MUSIC("musicPlayer","Музыка"), MINI_MODEL("miniModel","Модель"), MINI_INVENTORY("miniInventory","Инвентарь"), TARGET("targetHud","Цель"), NEAR("nearHud","Near"), CPS("cpsHud","CPS"), ROOM("roomHud","Комната"), NOTIFICATIONS("notifications","Уведомления"),
    MEDIA_2("media2Hud","Медиа 2"), MEDIA_3("media3Hud","Медиа 3"), MEDIA_4("media4Hud","Медиа 4"), MEDIA_5("media5Hud","Медиа 5"), MEDIA_6("media6Hud","Медиа 6"), MEDIA_7("media7Hud","Медиа 7"), MEDIA_8("media8Hud","Медиа 8");
    public final String option,title;
    HudElement(String option,String title){this.option=option;this.title=title;}
    public boolean media(){return this==MEDIA||name().startsWith("MEDIA_");}
    public static HudElement media(int index){return index==1?MEDIA:valueOf("MEDIA_"+index);}
    public int mediaIndex(){return this==MEDIA?1:media()?Integer.parseInt(name().substring(6)):0;}
    public HudPlacement defaults(){if(media()&&this!=MEDIA)return new HudPlacement(.18+(mediaIndex()-2)%4*.2,.32+(mediaIndex()-2)/4*.26,1,.5,0);return switch(this){
        case MEDIA_2,MEDIA_3,MEDIA_4,MEDIA_5,MEDIA_6,MEDIA_7,MEDIA_8->throw new AssertionError();
        case NOTIFICATIONS->new HudPlacement(.5,.88,1,.5,1);
        case MEDIA->new HudPlacement(.5,.12,1,.5,0);
        case WATERMARK->new HudPlacement(.02,.025,1,0,0);
        case KEYSTROKES->new HudPlacement(.02,.94,1,0,1);
        case COORDINATES->new HudPlacement(.98,.94,1,1,1);
        case ARMOR->new HudPlacement(.98,.12,1,1,0);
        case POTIONS->new HudPlacement(.02,.15,1,0,0);
        case KEYBINDS->new HudPlacement(.98,.55,1,1,.5);
        case MUSIC->new HudPlacement(.5,.82,1,.5,1);
        case MINI_MODEL->new HudPlacement(.02,.5,1,0,.5);
        case MINI_INVENTORY->new HudPlacement(.98,.79,1,1,1);
        case TARGET->new HudPlacement(.5,.62,1,.5,0);
        case CPS->new HudPlacement(.12,.94,1,0,1);
        case ROOM->new HudPlacement(.02,.3,1,0,0);
        case NEAR->new HudPlacement(.98,.02,1,1,0);
    };}
}
