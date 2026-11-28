package dev.freevisuals.client.ui;
import dev.freevisuals.client.FakePlayers;
import dev.freevisuals.client.render.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;
import java.util.function.Consumer;
public final class ItemPickerScreen extends VisualScreen {
 private final EquipmentSlot slot;private final Consumer<String> select;private List<ItemStack> filtered=List.of();private int page;private boolean all;private String lastQuery="",status="Нажми на предмет, чтобы выбрать";
 public ItemPickerScreen(Screen parent,EquipmentSlot slot,Consumer<String> select){super(parent,"Выбор предмета");this.slot=slot;this.select=select;all=slot==EquipmentSlot.MAINHAND||slot==EquipmentSlot.OFFHAND;fieldValue("query","",4096);refresh();}
 private void refresh(){lastQuery=fields.get("query").value.toLowerCase(Locale.ROOT).strip();filtered=BuiltInRegistries.ITEM.stream().map(i->i.getDefaultInstance()).filter(i->!i.isEmpty()).filter(i->{if(all)return true;var e=i.get(DataComponents.EQUIPPABLE);return e!=null&&e.slot()==slot;}).filter(i->lastQuery.isEmpty()||i.getHoverName().getString().toLowerCase(Locale.ROOT).contains(lastQuery)||BuiltInRegistries.ITEM.getKey(i.getItem()).toString().contains(lastQuery)).toList();page=Math.min(page,Math.max(0,(filtered.size()-1)/32));}
 protected void paint(GlassRenderer r){if(!lastQuery.equals(fields.get("query").value.toLowerCase(Locale.ROOT).strip())){page=0;refresh();}field(r,"query","Название, ID или minecraft:id[components]",28,105,620);button(r,"filter",all?"Все предметы":"Для этого слота",674,130,258,44,()->{all=!all;refresh();},true);box(r,28,196,904,330);for(int i=0;i<32&&page*32+i<filtered.size();i++){var item=filtered.get(page*32+i);float x=44+(i%8)*109,y=211+(i/8)*76;boolean hot=mx>=x&&mx<x+99&&my>=y&&my<y+66;r.glass(ox+x,oy+y,99,66,12,hot?.3f:0);r.itemIcon(ItemIcons.get(item),ox+x+31,oy+y+6,36);text(r,r.fit(item.getHoverName().getString(),85,9),x+7,y+48,9,hot?TEXT:MUTED);hit("item"+i,x,y,99,66,()->{select.accept(BuiltInRegistries.ITEM.getKey(item.getItem()).toString());onClose();},true);}button(r,"previous","Пред.",28,546,130,42,()->{page=Math.max(0,page-1);},page>0);text(r,(page+1)+" / "+Math.max(1,(filtered.size()+31)/32),180,560,12,MUTED);button(r,"next","След.",260,546,130,42,()->page++, (page+1)*32<filtered.size());button(r,"unequip","Снять предмет",540,546,180,42,()->{select.accept("");onClose();},true);button(r,"byId","Использовать ID",738,546,194,42,()->{try{FakePlayers.parse(fields.get("query").value);select.accept(fields.get("query").value);onClose();}catch(Exception e){status="Не распознан предмет или компоненты";}},true);text(r,r.fit(status,860,11),28,594,11,MUTED);}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){page=Math.clamp(page-(int)Math.signum(vertical),0,Math.max(0,(filtered.size()-1)/32));return true;}
}
