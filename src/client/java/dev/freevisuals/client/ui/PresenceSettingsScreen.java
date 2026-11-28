package dev.freevisuals.client.ui;
import net.minecraft.client.gui.screens.Screen;
public final class PresenceSettingsScreen extends VisualSettingsScreen {
 public PresenceSettingsScreen(Screen parent){super(parent,"presence","Discord Rich Presence");}
 public static void open(Screen parent){net.minecraft.client.Minecraft.getInstance().setScreen(new PresenceSettingsScreen(parent));}
}
