package dev.freevisuals.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public final class FreeTitleScreen extends Screen {
    private long closing;private Runnable pending;
    public FreeTitleScreen(){super(Component.literal("FreeVisuals"));}
    @Override protected void init(){
        int x=width/2-154,y=Math.round(height*.5f),row=29;
        add("Одиночная игра",x,y,151,()->minecraft.setScreen(new SelectWorldScreen(this)));
        add("Мультиплеер",x+157,y,151,()->minecraft.setScreen(new JoinMultiplayerScreen(this)));
        add("Настройки",x,y+row,151,()->minecraft.setScreen(new OptionsScreen(this,minecraft.options)));
        add("Аккаунты",x+157,y+row,151,()->AccountBridge.open(this));
        add("FreeVisuals",x,y+row*2,151,()->minecraft.setScreen(new GlassScreen(this)));
        add("Discord",x+157,y+row*2,151,()->PresenceSettingsScreen.open(this));
        add("Выйти из игры",width/2-50,height-32,100,()->minecraft.stop());
    }
    private void add(String label,int x,int y,int width,Runnable action){addRenderableWidget(Button.builder(Component.literal(label),b->{if(pending==null&&(!dev.freevisuals.client.FreeVisualsClient.CONFIG.enabled("menuIntro")||LaunchAnimation.dockTime()>.7)){pending=action;closing=System.nanoTime();}}).bounds(x,y,width,24).build());}
    @Override public void tick(){if(pending!=null&&System.nanoTime()-closing>170_000_000L){Runnable action=pending;pending=null;action.run();}}
    public float leaving(){return pending==null?1:1-LaunchAnimation.ease((System.nanoTime()-closing)/170_000_000f);}
    @Override public void renderBackground(GuiGraphics graphics,int mx,int my,float delta){if(!MenuSkin.background(this,graphics))super.renderBackground(graphics,mx,my,delta);}
    @Override public void render(GuiGraphics graphics,int mx,int my,float delta){super.render(graphics,mx,my,delta);}
    @Override public boolean shouldCloseOnEsc(){return false;}
}
