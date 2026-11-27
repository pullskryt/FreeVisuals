package dev.freevisuals.client.ui;
import dev.freevisuals.client.FakePlayers;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;
import java.util.function.Consumer;
public final class ItemPickerScreen extends Screen {
 private final Screen parent;private final EquipmentSlot slot;private final Consumer<String> select;private EditBox query;private final List<ItemSlotButton> buttons=new ArrayList<>();private List<ItemStack> filtered=List.of();private int page;private boolean all;private String status="Выбери предмет · поиск по названию или ID";
 public ItemPickerScreen(Screen parent,EquipmentSlot slot,Consumer<String> select){super(Component.literal("Выбор предмета"));this.parent=parent;this.slot=slot;this.select=select;all=slot==EquipmentSlot.MAINHAND||slot==EquipmentSlot.OFFHAND;}
 private int w(){return Math.min(520,width-24);}private int h(){return Math.min(300,height-16);}private int x(){return (width-w())/2;}private int y(){return (height-h())/2;}private int columns(){return w()>=400?8:6;}private int rows(){return Math.max(2,(h()-124)/34);}private int capacity(){return columns()*rows();}
 @Override protected void init(){int x=x(),y=y(),w=w(),h=h();String old=query==null?"":query.getValue();query=addRenderableWidget(new EditBox(font,x+18,y+44,w-36,20,Component.literal("Поиск")));query.setBordered(false);query.setMaxLength(4096);query.setValue(old);query.setHint(Component.literal("Название предмета или minecraft:id[components]"));query.setResponder(q->{page=0;refresh();});int cw=(w-36)/5;String[] labels={"Назад","Пред.","Далее","Снять","По ID"};for(int i=0;i<5;i++){final int n=i;addRenderableWidget(Button.builder(Component.literal(labels[i]),b->{switch(n){case 0->onClose();case 1->{page=Math.max(0,page-1);refresh();}case 2->{page=Math.min(Math.max(0,(filtered.size()-1)/capacity()),page+1);refresh();}case 3->choose("");case 4->{try{FakePlayers.parse(query.getValue());choose(query.getValue());}catch(Exception e){status="Не распознан предмет или его компоненты";}}}}).bounds(x+18+i*cw,y+h-34,cw-4,22).build());}addRenderableWidget(Button.builder(Component.literal(all?"Все предметы":"Для этого слота"),b->{all=!all;b.setMessage(Component.literal(all?"Все предметы":"Для этого слота"));page=0;refresh();}).bounds(x+18,y+70,130,20).build());refresh();setInitialFocus(query);}
 private void refresh(){for(var b:buttons)removeWidget(b);buttons.clear();String q=query.getValue().toLowerCase(Locale.ROOT).strip();filtered=BuiltInRegistries.ITEM.stream().map(i->i.getDefaultInstance()).filter(i->!i.isEmpty()).filter(i->{if(all)return true;var e=i.get(DataComponents.EQUIPPABLE);return e!=null&&e.slot()==slot;}).filter(i->q.isEmpty()||i.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)||BuiltInRegistries.ITEM.getKey(i.getItem()).toString().contains(q)).toList();page=Math.clamp(page,0,Math.max(0,(filtered.size()-1)/capacity()));int cell=(w()-36)/columns();for(int i=0;i<capacity()&&page*capacity()+i<filtered.size();i++){var stack=filtered.get(page*capacity()+i);var b=new ItemSlotButton(x()+18+i%columns()*cell,y()+97+i/columns()*34,cell-4,29,"Предмет",()->stack,true,()->choose(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));buttons.add(addRenderableWidget(b));}}
 private void choose(String command){select.accept(command);onClose();}
 @Override public void render(GuiGraphics g,int mx,int my,float delta){int x=x(),y=y(),w=w(),h=h();GuiStyles.render(g,"item_picker",0,0,r->{r.panel(x,y,w,h,20,0);r.heading("Выбор предмета",x+18,y+13,18,0xFFF4E9FF);r.text((page+1)+" / "+Math.max(1,(filtered.size()+capacity()-1)/capacity()),x+w-65,y+19,9,0xFFD3B0F8);r.glass(x+12,y+39,w-24,28,10,0);r.text(r.fit(status,w-180,8),x+158,y+76,8,0xFFBFA5D2);});super.render(g,mx,my,delta);}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){page=Math.clamp(page-(int)Math.signum(vertical),0,Math.max(0,(filtered.size()-1)/capacity()));refresh();return true;}
 @Override public void onClose(){float k=minecraft.getWindow().getWidth()/(float)width;ClosingWindows.request(this,parent,x()*k,y()*k,w()*k,h()*k);}
 @Override public boolean isPauseScreen(){return false;}
}
