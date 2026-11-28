package dev.freevisuals.client.ui;
import dev.freevisuals.client.*;
import dev.freevisuals.client.render.*;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
public final class FakePlayerScreen extends VisualScreen {
 private String[] gear=FreeVisualsClient.CONFIG.fakeGear.clone();private String status="Нажми на слот, чтобы выбрать предмет";
 public FakePlayerScreen(Screen parent){super(parent,"Fake Player");fieldValue("name",FreeVisualsClient.CONFIG.fakeName,28);}
 protected void paint(GlassRenderer r){var s=FreeVisualsClient.CONFIG;box(r,28,108,552,466);field(r,"name","Имя игрока",50,131,508);String[] names={"Шлем","Нагрудник","Поножи","Ботинки","Правая рука","Левая рука"};for(int i=0;i<6;i++){int slot=i;float x=50+(i%2)*260,y=226+(i/2)*87;var item=FakePlayers.preview(i,gear[i]);box(r,x,y,248,73);r.itemIcon(ItemIcons.get(item),ox+x+12,oy+y+17,36);text(r,names[i],x+60,y+13,12,MUTED);text(r,r.fit(item.isEmpty()?"Не выбран":item.getHoverName().getString(),170,13),x+60,y+38,13,TEXT);hit("gear"+i,x,y,248,73,()->minecraft.setScreen(new ItemPickerScreen(this,FakePlayers.SLOTS[slot],value->gear[slot]=value)),true);}
  button(r,"apply","Применить",50,510,248,44,()->{if(minecraft.level==null){status="Сначала войди в мир";return;}try{for(String item:gear)FakePlayers.parse(item);s.fakeName=fields.get("name").value.strip();s.fakeGear=gear.clone();FakePlayers.update();s.set("fakePlayer",1);save();status="Игрок создан";}catch(Exception e){status="Проверь экипировку";}},true);button(r,"removeFake","Удалить игрока",310,510,248,44,()->{s.set("fakePlayer",0);FakePlayers.remove();save();status="Игрок удалён";},s.enabled("fakePlayer"));
  box(r,602,108,330,466);range(r,"fakeHealth",622,132,290);range(r,"fakeDamage",622,214,290);toggle(r,"fakeInfiniteTotems","Бесконечные тотемы","Пополнять запас у игрока",622,300,290);button(r,"pvp","PvP-набор",622,395,290,42,()->gear=new String[]{"minecraft:netherite_helmet","minecraft:netherite_chestplate","minecraft:netherite_leggings","minecraft:netherite_boots","minecraft:netherite_sword","minecraft:totem_of_undying"},true);button(r,"copyGear","Моя экипировка",622,452,290,42,()->{String[] previous=s.fakeGear;FakePlayers.copyGear();gear=s.fakeGear.clone();s.fakeGear=previous;},minecraft.player!=null);button(r,"clearGear","Снять всё",622,508,290,42,()->Arrays.fill(gear,""),true);text(r,r.fit(status,904,12),28,587,12,MUTED);
 }
}
