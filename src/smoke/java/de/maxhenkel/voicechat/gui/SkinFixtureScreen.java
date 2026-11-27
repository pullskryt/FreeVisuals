package de.maxhenkel.voicechat.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Test fixture only; never packaged in the mod. */
public final class SkinFixtureScreen extends Screen {
    protected int guiLeft=90,guiTop=60,xSize=248,ySize=219;
    public SkinFixtureScreen(){super(null,null,Component.literal("Voice Chat"));width=428;height=339;}
}
