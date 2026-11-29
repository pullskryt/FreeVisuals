package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.input.FeatureBindings;
import dev.freevisuals.client.config.Catalog;
import dev.freevisuals.client.render.GlassRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import org.lwjgl.glfw.GLFW;

public final class FeatureBindScreen extends VisualScreen {
 private final String feature;private boolean listening=true;private String status="";
 public FeatureBindScreen(Screen parent,String feature){super(parent,"Бинд · "+Catalog.find(feature).title());this.feature=feature;}
 private void assign(int code){var s=FreeVisualsClient.CONFIG;status=FeatureBindings.conflict(s,feature,code);if(!status.isBlank())return;if(code==-1)s.featureBinds.remove(feature);else s.featureBinds.put(feature,code);save();listening=false;status=code==-1?"Бинд снят":"Сохранено: "+GlassScreen.keyName(code);}
 protected void paint(GlassRenderer r){box(r,28,108,904,352);heading(r,listening?"Нажми клавишу или кнопку мыши":"Бинд функции сохранён",52,140);text(r,"Бинд переключает включение функции одним нажатием",52,184,15,MUTED);String key=GlassScreen.keyName(FreeVisualsClient.CONFIG.featureBinds.getOrDefault(feature,-1));r.heading(listening?"Ожидаю нажатие…":key,ox+52,oy+238,30,TEXT);text(r,"Esc — отмена · Delete / Backspace — снять · колесо мыши тоже поддерживается",52,305,13,MUTED);text(r,r.fit(status,840,13),52,379,13,TEXT);button(r,"listen","Назначить заново",28,494,284,44,()->{listening=true;status="";},true);button(r,"clear","Снять бинд",338,494,284,44,()->assign(-1),true);button(r,"done","Готово",648,494,284,44,this::onClose,true);}
 @Override public boolean keyPressed(KeyEvent e){if(!listening)return super.keyPressed(e);if(e.key()==GLFW.GLFW_KEY_ESCAPE){listening=false;status="Назначение отменено";return true;}assign(e.key()==GLFW.GLFW_KEY_DELETE||e.key()==GLFW.GLFW_KEY_BACKSPACE?-1:e.key());return true;}
 @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){float x=(float)e.x()*minecraft.getWindow().getWidth()/width/scale-ox,y=(float)e.y()*minecraft.getWindow().getHeight()/height/scale-oy;if(!listening||y>=494&&y<538||x>=824&&y<82)return super.mouseClicked(e,doubled);assign(-100-e.button());return true;}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(listening&&vertical!=0){assign(vertical>0?-110:-111);return true;}return super.mouseScrolled(x,y,horizontal,vertical);}
}
