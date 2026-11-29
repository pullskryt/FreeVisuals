package dev.freevisuals.client.notifications;
import java.util.*;

/** Edge-triggered alerts with recovery hysteresis, bounded repeats and per-rule cooldown. */
public final class AlertEngine {
 public record Reading(double value,String item,String key){public boolean valid(){return Double.isFinite(value)&&value>=0;}}
 public record Sample(String session,boolean active,Map<AlertRule.Metric,Reading> values){}
 public record Event(AlertRule rule,String body){}
 private static final class State {boolean low;String item="",configuration="";long sent=Long.MIN_VALUE/2;}
 private final Map<String,State> states=new HashMap<>();private String session="";
 public List<Event> update(List<AlertRule> rules,Sample sample,long now){
  if(!sample.active||!sample.session.equals(session)){states.clear();session=sample.session;if(!sample.active)return List.of();}
  states.keySet().retainAll(rules.stream().map(AlertRule::id).toList());var result=new ArrayList<Event>();
  for(var rule:rules){var reading=sample.values.get(rule.metric());if(!rule.enabled()||reading==null||!reading.valid()){states.remove(rule.id());continue;}var state=states.computeIfAbsent(rule.id(),id->new State());String config=rule.metric()+"/"+rule.threshold();if(!state.configuration.equals(config)){state.low=false;state.configuration=config;}
   double recovery=rule.metric()==AlertRule.Metric.HEALTH?1:rule.metric()==AlertRule.Metric.HUNGER||rule.metric()==AlertRule.Metric.SPACE?1:3;boolean low=reading.value<=rule.threshold();if(reading.value>rule.threshold()+recovery)state.low=false;
   boolean changedItem=!state.item.equals(reading.key),repeat=state.low&&rule.repeatSeconds()>0&&now-state.sent>=rule.repeatSeconds()*1_000_000_000L;
   if(low&&(!state.low||changedItem||repeat)&&now-state.sent>=5_000_000_000L){String value=format(reading.value)+(switch(rule.metric()){case TOOL,ARMOR,AIR->"%";case HEALTH->" HP";default->"";});String body=rule.text().replace("{value}",value).replace("{item}",reading.item).replace("{threshold}",format(rule.threshold()));result.add(new Event(rule,body));state.sent=now;state.low=true;}
   state.item=reading.key;
  }return List.copyOf(result);
 }
 public void reset(){states.clear();session="";}
 private static String format(double n){return n==Math.rint(n)?String.valueOf((int)n):String.format(Locale.ROOT,"%.1f",n);}
}
