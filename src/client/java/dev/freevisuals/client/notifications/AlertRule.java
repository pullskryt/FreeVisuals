package dev.freevisuals.client.notifications;
import com.google.gson.*;
import java.util.*;

/** User-owned threshold rule. Values and text are bounded before they reach the HUD. */
public record AlertRule(String id,Metric metric,boolean enabled,double threshold,int repeatSeconds,String title,String text,int severity,int sound) {
 public enum Metric {
  HEALTH("Здоровье","HP · 2 HP = одно сердце",1,40,6), HUNGER("Голод","Единицы · 2 = один значок",0,20,6), TOOL("Инструмент в руках","Прочность · %",1,100,10), ARMOR("Броня","Прочность · %",1,100,10), AIR("Воздух под водой","Осталось · %",1,100,20), SPACE("Свободные слоты","Пустых слотов в инвентаре",0,35,1);
  public final String title,unit;public final double min,max,initial;
  Metric(String title,String unit,double min,double max,double initial){this.title=title;this.unit=unit;this.min=min;this.max=max;this.initial=initial;}
 }
 public AlertRule {if(id==null||!id.matches("[a-f0-9-]{36}"))id=UUID.randomUUID().toString();Objects.requireNonNull(metric);threshold=Double.isFinite(threshold)?Math.clamp(threshold,metric.min,metric.max):metric.initial;repeatSeconds=Math.clamp(repeatSeconds,0,600);title=clean(title,70);text=clean(text,180);if(title.isBlank())title=metric.title;severity=Math.clamp(severity,0,2);sound=Math.clamp(sound,-2,5);}
 private static String clean(String s,int limit){return s==null?"":s.codePoints().filter(c->!Character.isISOControl(c)).limit(limit).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();}
 public static AlertRule create(Metric metric){return new AlertRule(UUID.randomUUID().toString(),metric,true,metric.initial,0,switch(metric){case HEALTH->"Мало здоровья";case HUNGER->"Пора поесть";case TOOL->"Инструмент скоро сломается";case ARMOR->"Броня износилась";case AIR->"Воздух заканчивается";case SPACE->"Инвентарь почти заполнен";},"{item} · осталось {value}",1,-1);}
 public static List<AlertRule> defaults(){var list=new ArrayList<AlertRule>();for(var metric:Metric.values()){var rule=create(metric);if(metric==Metric.SPACE)rule=new AlertRule(rule.id,metric,false,rule.threshold,0,rule.title,rule.text,1,-1);list.add(rule);}return list;}
 public JsonObject json(){var o=new JsonObject();o.addProperty("id",id);o.addProperty("metric",metric.name());o.addProperty("enabled",enabled);o.addProperty("threshold",threshold);o.addProperty("repeat",repeatSeconds);o.addProperty("title",title);o.addProperty("text",text);o.addProperty("severity",severity);o.addProperty("sound",sound);return o;}
 public static AlertRule parse(JsonObject o){return new AlertRule(o.get("id").getAsString(),Metric.valueOf(o.get("metric").getAsString()),o.get("enabled").getAsBoolean(),o.get("threshold").getAsDouble(),o.get("repeat").getAsInt(),o.get("title").getAsString(),o.get("text").getAsString(),o.get("severity").getAsInt(),o.get("sound").getAsInt());}
}
