package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Catalog;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
public final class UiValueSlider extends AbstractSliderButton {
 private final String key;
 public UiValueSlider(int x,int y,int w,int h,String key){super(x,y,w,h,Component.empty(),(FreeVisualsClient.CONFIG.value(key)-Catalog.find(key).min())/(Catalog.find(key).max()-Catalog.find(key).min()));this.key=key;updateMessage();}
 @Override protected void updateMessage(){if(key!=null)setMessage(Component.literal(Catalog.find(key).title()+": "+FreeVisualsClient.CONFIG.integer(key)));}
 @Override protected void applyValue(){var option=Catalog.find(key);FreeVisualsClient.CONFIG.set(key,option.min()+value*(option.max()-option.min()));updateMessage();}
 @Override public void onClick(MouseButtonEvent event,boolean doubled){UiSounds.click();super.onClick(event,doubled);}
}
