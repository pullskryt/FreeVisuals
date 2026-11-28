package dev.freevisuals.client.ui;
import net.minecraft.client.gui.screens.Screen;
public final class StreamerSettingsScreen extends VisualSettingsScreen {
 public StreamerSettingsScreen(Screen parent){super(parent,"streamer","Streamer Mode");}
 public static void open(Screen parent){net.minecraft.client.Minecraft.getInstance().setScreen(new StreamerSettingsScreen(parent));}
}
