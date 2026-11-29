package dev.freevisuals.client.notifications;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.GlassRenderer;
import dev.freevisuals.client.ui.VisualScreen;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

public final class AlertRulesScreen extends VisualScreen {
 private int page;
 public AlertRulesScreen(Screen parent){super(parent,"Свои предупреждения");}
 protected void paint(GlassRenderer r){var rules=FreeVisualsClient.CONFIG.alertRules;toggle(r,"notifyPlayer","Следить за состоянием игрока","Порог, текст, повтор и звук для каждого правила",28,108,628);button(r,"add","Добавить правило",676,120,256,44,()->minecraft.setScreen(new Edit(this,AlertRule.create(AlertRule.Metric.HEALTH))),rules.size()<32);
  page=Math.min(page,Math.max(0,(rules.size()-1)/5));for(int i=0;i<5&&page*5+i<rules.size();i++){var rule=rules.get(page*5+i);float y=197+i*68;box(r,28,y,904,58);text(r,r.fit(rule.title(),450,15),46,y+9,15,TEXT);text(r,rule.metric().title+" ≤ "+rule.threshold()+" · "+(rule.enabled()?"включено":"выключено")+(rule.repeatSeconds()==0?" · один раз":" · повтор "+rule.repeatSeconds()+" с"),46,y+33,11,MUTED);button(r,"edit"+i,"Настроить",748,y+10,166,38,()->minecraft.setScreen(new Edit(this,rule)),true);}
  button(r,"prev","Пред.",28,554,144,36,()->page=Math.max(0,page-1),page>0);button(r,"next","След.",188,554,144,36,()->page++, (page+1)*5<rules.size());text(r,"Не спамит каждый тик · новые срабатывания после восстановления",356,565,12,MUTED);
 }
 private static final class Edit extends VisualScreen {
  private AlertRule rule;private double threshold,repeat;private boolean enabled;private int metric,severity,sound;private String status="";
  Edit(Screen parent,AlertRule rule){super(parent,"Правило уведомления");this.rule=rule;metric=rule.metric().ordinal();threshold=rule.threshold();repeat=rule.repeatSeconds();enabled=rule.enabled();severity=rule.severity();sound=rule.sound();fieldValue("title",rule.title(),70);fieldValue("text",rule.text(),180);}
  private AlertRule build(){return new AlertRule(rule.id(),AlertRule.Metric.values()[metric],enabled,threshold,(int)repeat,fields.get("title").value,fields.get("text").value,severity,sound);}
  protected void paint(GlassRenderer r){var condition=AlertRule.Metric.values()[metric];box(r,28,108,438,430);box(r,488,108,444,430);button(r,"metric",condition.title,48,130,398,42,()->{metric=(metric+1)%AlertRule.Metric.values().length;threshold=AlertRule.Metric.values()[metric].initial;},true);
   control(r,"threshold","Срабатывать при ≤ "+(int)threshold,condition.unit,48,202,398,condition.min,condition.max,threshold,v->threshold=Math.rint(v));control(r,"repeat","Повтор: "+(repeat==0?"выключен":(int)repeat+" сек"),"После восстановления правило включается заново",48,312,398,0,600,repeat,v->repeat=Math.round(v/10)*10);
   toggle(r,"enabled","Правило включено","В выживании, пока игрок жив",48,430,398,enabled,()->enabled=!enabled);
   field(r,"title","Заголовок",508,130,404);field(r,"text","Текст уведомления",508,233,404);text(r,"{value} — остаток · {item} — предмет / показатель",508,320,11,MUTED);text(r,"{threshold} — выбранный порог",508,345,11,MUTED);
   button(r,"severity","Вид: "+new String[]{"Информация","Предупреждение","Ошибка"}[severity],508,389,404,38,()->severity=(severity+1)%3,true);button(r,"sound","Звук: "+soundName(sound),508,446,404,42,()->sound=sound==5?-2:sound+1,true);
   button(r,"save","Сохранить",28,554,280,40,()->{var rules=FreeVisualsClient.CONFIG.alertRules;var next=build();int index=-1;for(int i=0;i<rules.size();i++)if(rules.get(i).id().equals(rule.id()))index=i;if(index>=0)rules.set(index,next);else if(rules.size()<32)rules.add(next);save();minecraft.setScreen(parent);},true);
   button(r,"test","Проверить с примером",326,554,280,40,()->{var next=build();Notifications.post(NotificationFeed.Type.values()[new int[]{0,2,3}[severity]],NotificationFeed.Channel.SYSTEM,next.title(),next.text().replace("{value}",String.valueOf((int)threshold)).replace("{item}","Алмазная кирка").replace("{threshold}",String.valueOf((int)threshold)),NotificationFeed.Action.NONE,sound);},true);
   button(r,"delete","Удалить",624,554,308,40,()->{FreeVisualsClient.CONFIG.alertRules.removeIf(v->v.id().equals(rule.id()));save();minecraft.setScreen(parent);},true);
  }
  private void control(GlassRenderer r,String id,String title,String hint,float x,float y,float w,double min,double max,double value,java.util.function.DoubleConsumer set){text(r,title,x,y,15,TEXT);text(r,hint,x,y+28,11,MUTED);r.solid(ox+x,oy+y+64,w,4,2,0x35FFFFFF);float t=(float)((value-min)/(max-min));r.solid(ox+x,oy+y+64,w*t,4,2,accent());r.solid(ox+x+w*t-6,oy+y+60,12,12,6,TEXT);slider(id,x,y+49,w,30,px->set.accept(min+Math.clamp((px-x)/w,0,1)*(max-min)));}
 }
 public static String soundName(int index){return index==-2?"без звука":index==-1?"по виду уведомления":Notifications.typeName(NotificationFeed.Type.values()[index]);}
}
