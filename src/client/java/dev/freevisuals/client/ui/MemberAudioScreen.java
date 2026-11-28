package dev.freevisuals.client.ui;
import net.minecraft.client.gui.screens.Screen;
import java.util.UUID;
public final class MemberAudioScreen extends VisualSettingsScreen {
 public MemberAudioScreen(Screen parent,UUID id,String name){super(parent,"member","Громкость участника");member=id;memberName=name;}
}
