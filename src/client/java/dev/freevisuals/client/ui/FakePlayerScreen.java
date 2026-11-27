package dev.freevisuals.client.ui;
import dev.freevisuals.client.*;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class FakePlayerScreen extends Screen {
 private final Screen parent;private EditBox name;private String[] gear=FreeVisualsClient.CONFIG.fakeGear.clone();private String feedback="Предметы выбираются нажатием по слоту · ПКМ — снять";private final List<ItemSlotButton> slots=new ArrayList<>();
 public FakePlayerScreen(Screen parent){super(Component.literal("Fake Player"));this.parent=parent;}
 private int w(){return Math.min(520,width-24);}private int h(){return Math.min(330,height-16);}private int x(){return (width-w())/2;}private int y(){return (height-h())/2;}private boolean small(){return h()<300;}private int start(){return small()?64:82;}private int step(){return small()?23:38;}private int stats(){return start()+step()*3+5;}
 private void button(String label,int x,int y,int w,int h,Runnable action){addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x,y,w,h).build());}
 @Override protected void init(){int x=x(),y=y(),w=w(),h=h();var s=FreeVisualsClient.CONFIG;String old=name==null?s.fakeName:name.getValue();name=addRenderableWidget(new EditBox(font,x+67,y+(small()?37:48),w-87,19,Component.literal("Имя")));name.setMaxLength(28);name.setValue(old);name.setBordered(false);button("×",x+w-40,y+10,24,22,this::onClose);slots.clear();String[] labels={"Шлем","Нагрудник","Поножи","Ботинки","Правая рука","Левая рука"};int col=(w-42)/2;
 for(int i=0;i<6;i++){final int index=i;var slot=new ItemSlotButton(x+18+i%2*(col+6),y+start()+i/2*step(),col,small()?20:32,labels[i],()->FakePlayers.preview(index,gear[index]),false,()->minecraft.setScreen(new ItemPickerScreen(this,FakePlayers.SLOTS[index],value->gear[index]=value)));slots.add(addRenderableWidget(slot));}
 int sy=y+stats(),half=(w-42)/2;addRenderableWidget(new UiValueSlider(x+18,sy,half,20,"fakeHealth"));addRenderableWidget(new UiValueSlider(x+24+half,sy,half,20,"fakeDamage"));button("Бесконечные тотемы · "+(s.enabled("fakeInfiniteTotems")?"Вкл":"Выкл"),x+18,sy+24,w-36,20,()->{s.toggle("fakeInfiniteTotems");rebuild();});
 if(!small()){int bw=(w-48)/3;button("PvP-набор",x+18,sy+50,bw,22,()->{gear=new String[]{"minecraft:netherite_helmet","minecraft:netherite_chestplate","minecraft:netherite_leggings","minecraft:netherite_boots","minecraft:netherite_sword","minecraft:totem_of_undying"};rebuild();});button("Тотем в руку",x+24+bw,sy+50,bw,22,()->{gear[5]="minecraft:totem_of_undying";rebuild();});button("Снять всё",x+30+bw*2,sy+50,bw,22,()->{Arrays.fill(gear,"");rebuild();});}
 int bw=(w-48)/3;button("Применить",x+18,y+h-32,bw,22,this::apply);button("Моя экипировка",x+24+bw,y+h-32,bw,22,()->{String[] oldGear=s.fakeGear;FakePlayers.copyGear();gear=s.fakeGear.clone();s.fakeGear=oldGear;rebuild();});button(s.enabled("fakePlayer")?"Удалить игрока":"Готово",x+30+bw*2,y+h-32,bw,22,()->{if(s.enabled("fakePlayer")){s.set("fakePlayer",0);FakePlayers.remove();FreeVisualsClient.safeSave();feedback="Игрок удалён";rebuild();}else onClose();});setInitialFocus(name);}
 private void rebuild(){String draft=name.getValue();clearWidgets();init();name.setValue(draft);}
 private void apply(){var s=FreeVisualsClient.CONFIG;if(minecraft.level==null){feedback="Сначала войди в мир";return;}try{for(String item:gear)FakePlayers.parse(item);s.fakeName=name.getValue().strip();s.fakeGear=gear.clone();FakePlayers.update();s.set("fakePlayer",1);FreeVisualsClient.safeSave();feedback="Игрок готов · без тотема восстанавливается после смерти";rebuild();}catch(Exception e){feedback="Не удалось применить экипировку";}}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void render(GuiGraphics g,int mx,int my,float delta){int x=x(),y=y(),w=w(),h=h();GuiStyles.render(g,"fake_player_settings",0,0,r->{r.panel(x,y,w,h,20,0);r.heading("Fake Player",x+18,y+12,19,0xFFF4E9FF);r.text(r.fit(feedback,w-198,8),x+150,y+19,8,0xFFC3AAD7);r.text("Имя",x+18,y+(small()?41:52),9,0xFFD7C1EB);r.glass(x+60,y+(small()?33:44),w-74,27,9,0);});super.render(g,mx,my,delta);}
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean doubled){if(e.button()==1){for(int i=0;i<slots.size();i++){var b=slots.get(i);if(e.x()>=b.getX()&&e.x()<b.getRight()&&e.y()>=b.getY()&&e.y()<b.getBottom()){gear[i]="";UiSounds.click();return true;}}}return super.mouseClicked(e,doubled);}
 @Override public void onClose(){var s=FreeVisualsClient.CONFIG;FreeVisualsClient.safeSave();float k=minecraft.getWindow().getWidth()/(float)width;ClosingWindows.request(this,parent,x()*k,y()*k,w()*k,h()*k);}
}
