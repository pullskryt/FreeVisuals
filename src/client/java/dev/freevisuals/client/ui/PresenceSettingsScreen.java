package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.presence.DiscordPresence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Public Application ID + uploaded asset key only; never asks for a bot token. */
public final class PresenceSettingsScreen extends Screen {
    private final Screen parent;
    private EditBox application,asset;
    private Button save;
    private String feedback="";
    private long feedbackAt;
    public PresenceSettingsScreen(Screen parent){super(Component.literal("Discord Rich Presence"));this.parent=parent;}
    public static void open(Screen parent){Minecraft.getInstance().setScreen(new PresenceSettingsScreen(parent));}
    @Override protected void init(){
        int w=Math.min(340,width-36),x=(width-w)/2,y=Math.max(57,height/2-51);
        String oldId=application==null?FreeVisualsClient.CONFIG.discordApplicationId:application.getValue(),oldAsset=asset==null?FreeVisualsClient.CONFIG.discordAssetKey:asset.getValue();
        application=addRenderableWidget(new EditBox(font,x,y,w,20,Component.literal("Application ID")));application.setBordered(false);application.setMaxLength(20);application.setValue(oldId);application.setResponder(v->validate());
        asset=addRenderableWidget(new EditBox(font,x,y+43,w,20,Component.literal("Asset key")));asset.setBordered(false);asset.setMaxLength(128);asset.setValue(oldAsset);asset.setResponder(v->validate());
        save=addRenderableWidget(Button.builder(Component.literal("Сохранить и включить"),b->save()).bounds(x,y+79,w,22).build());
        addRenderableWidget(Button.builder(Component.literal("Отключить"),b->{FreeVisualsClient.CONFIG.set("discordPresence",0);FreeVisualsClient.safeSave();feedback="Discord Presence выключен";feedbackAt=System.nanoTime();}).bounds(x,y+108,(w-6)/2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Назад"),b->onClose()).bounds(x+(w+6)/2,y+108,(w-6)/2,20).build());
        validate();setInitialFocus(application);
    }
    private void validate(){if(save!=null&&application!=null&&asset!=null)save.active=DiscordPresence.validApplicationId(application.getValue().strip())&&DiscordPresence.validAsset(asset.getValue().strip());}
    private void save(){
        String id=application.getValue().strip(),key=asset.getValue().strip();if(!DiscordPresence.validApplicationId(id)||!DiscordPresence.validAsset(key))return;
        var settings=FreeVisualsClient.CONFIG;settings.discordApplicationId=id;settings.discordAssetKey=key;settings.set("discordPresence",1);
        feedbackAt=System.nanoTime();feedback=FreeVisualsClient.safeSave()?"Сохранено. Подключаемся к открытому Discord…":"Не удалось сохранить настройки";
    }
    @Override public void render(GuiGraphics graphics,int mx,int my,float delta){
        int w=Math.min(340,width-36),x=(width-w)/2,y=Math.max(57,height/2-51);
        String status=feedback.isBlank()||System.nanoTime()-feedbackAt>2_000_000_000L?(FreeVisualsClient.PRESENCE==null?"Запусти Discord на компьютере":FreeVisualsClient.PRESENCE.status()):feedback;
        dev.freevisuals.client.render.GuiStyles.render(graphics,"presence_settings",0,0,r->{
            r.heading("Discord Rich Presence",width/2f-r.headingWidth("Discord Rich Presence",17)/2,31,17,0xFFF2E7FB);
            r.text("Application ID из Discord Developer Portal",x,y-16,8,0xFFD2C2E3);
            r.glass(x-5,y-5,w+10,28,10,0);
            r.text("Ключ картинки в Rich Presence / Art Assets",x,y+27,8,0xFFD2C2E3);
            r.glass(x-5,y+38,w+10,28,10,0);
            r.text(r.fit(status,w,8),x,y+139,8,0xFFD4B1FF);
            r.centeredText("Режим игры · время сессии · логотип FreeVisuals",0,height-18,width,12,7,0xFFB7A3CC);
        });
        super.render(graphics,mx,my,delta);
    }

 @Override public void tick(){ClosingWindows.tick(this);}
    @Override public void onClose(){ClosingWindows.request(this,parent);}
}
