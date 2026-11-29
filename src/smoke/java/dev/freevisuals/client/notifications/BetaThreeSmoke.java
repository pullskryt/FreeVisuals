package dev.freevisuals.client.notifications;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.cosmetic.CosmeticModels;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;
import java.nio.file.*;

public final class BetaThreeSmoke {
 private static int checks;private static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 private static AlertEngine.Sample sample(double health){return new AlertEngine.Sample("world",true,Map.of(AlertRule.Metric.HEALTH,new AlertEngine.Reading(health,"Здоровье","health")));}
 public static void main(String[] args)throws Exception {
  var rule=AlertRule.create(AlertRule.Metric.HEALTH);var engine=new AlertEngine();long now=10_000_000_000L;
  check(engine.update(List.of(rule),sample(20),now).isEmpty(),"Healthy player warned");check(engine.update(List.of(rule),sample(6),now).size()==1,"Threshold crossing missing");for(int i=1;i<200;i++)check(engine.update(List.of(rule),sample(4),now+i*1_000_000_000L).isEmpty(),"Alert spam while low");
  check(engine.update(List.of(rule),sample(6.8),now+210_000_000_000L).isEmpty(),"Hysteresis recovery too early");check(engine.update(List.of(rule),sample(5),now+220_000_000_000L).isEmpty(),"Health jitter re-triggered");engine.update(List.of(rule),sample(8),now+230_000_000_000L);check(engine.update(List.of(rule),sample(2),now+240_000_000_000L).size()==1,"Recovered condition did not re-arm");
  var repeating=new AlertRule(rule.id(),rule.metric(),true,6,20,rule.title(),"{item}: {value}; порог {threshold}",2,3);engine.reset();check(engine.update(List.of(repeating),sample(3),now).getFirst().body().equals("Здоровье: 3 HP; порог 6"),"Template values wrong");check(engine.update(List.of(repeating),sample(3),now+19_000_000_000L).isEmpty(),"Early repeat");check(engine.update(List.of(repeating),sample(3),now+20_000_000_000L).size()==1,"Repeat missing");
  check(engine.update(List.of(repeating),new AlertEngine.Sample("world",false,Map.of()),now+40_000_000_000L).isEmpty(),"Inactive/dead player warned");check(engine.update(List.of(repeating),sample(2),now+50_000_000_000L).size()==1,"New session not armed");
  for(var metric:AlertRule.Metric.values()){var r=AlertRule.create(metric);var e=new AlertEngine();var values=new EnumMap<AlertRule.Metric,AlertEngine.Reading>(AlertRule.Metric.class);values.put(metric,new AlertEngine.Reading(1,"Алмазная кирка","mainhand/tool"));var events=e.update(List.of(r),new AlertEngine.Sample("w",true,values),now);check(events.size()==1,"Metric trigger wrong "+metric);check(e.update(List.of(r),new AlertEngine.Sample("w",true,values),now+30_000_000_000L).isEmpty(),"Metric repeated "+metric);}
  var feed=new NotificationFeed();for(int i=0;i<10;i++)feed.post(NotificationFeed.Type.INFO,NotificationFeed.Channel.MODULE,"Module "+i,"info",NotificationFeed.Action.NONE,now,true);feed.advance(now,5_000_000_000L);feed.post(NotificationFeed.Type.ERROR,NotificationFeed.Channel.PLAYER,"Мало здоровья","2 HP",NotificationFeed.Action.NONE,now+1,true,3);var promoted=feed.advance(now+1,5_000_000_000L);check(promoted.stream().anyMatch(e->e.title().equals("Мало здоровья")),"Critical player warning stuck behind module queue");check(feed.toasts().size()==3,"Alert priority broke visible bound");
  var settings=Settings.detached();settings.alertRules.clear();settings.alertRules.add(repeating);settings.notificationFiles.put("WARNING","aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa.ogg");settings.notificationNames.put("WARNING","Private file.wav");var copy=Settings.detached();copy.apply(settings.snapshot());check(copy.alertRules.equals(settings.alertRules)&&copy.notificationFiles.equals(settings.notificationFiles),"Local rules/sound not persisted");var shared=ConfigKey.decode(ConfigKey.encode(settings));check(!shared.has("notificationAudio"),"Private sound files leaked into share key");copy.apply(shared);check(copy.alertRules.equals(settings.alertRules),"Rules missing in shared configuration");
  // Cat ears should seat on a head with half-width .25; both bases stay on its top face.
  var ears=CosmeticModels.headpiece(4,0xEEEEFF,0xBD86FF);for(var mesh:List.of(ears.surface(),ears.light())){float[] data=mesh.data();for(int i=0;i<data.length;i+=9){check(Math.abs(data[i])<=.255f,"Cat ears hang outside head sides");check(data[i+1]+.1f>=.475f&&data[i+1]+.1f<=.85f,"Cat ear base or tip misplaced");for(float pitch:new float[]{-.8f,0,.8f}){var bone=new Matrix4f().translate(0,1.5f,0).rotateY(.7f).rotateX(pitch);var point=new Vector3f(data[i],data[i+1],data[i+2]);var back=new Matrix4f(bone).invert().transformPosition(bone.transformPosition(new Vector3f(point)));check(back.distance(point)<.0001,"Ear slips with head pose");}}}
  System.out.println("BETA3_OK checks="+checks+"; editable threshold rules, cooldown/hysteresis, repeats, sessions, all six metrics, templates, private audio settings, shared rules, cat-ear seating");
 }
}
