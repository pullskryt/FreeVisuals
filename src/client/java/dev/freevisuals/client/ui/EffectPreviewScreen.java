package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.effects.*;
import dev.freevisuals.client.render.*;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

/** RMB opens the live stage and all of the feature's settings together. */
public final class EffectPreviewScreen extends VisualScreen {
 public static final List<String> SUPPORTED=List.of("hitEffects","killEffects","jumpCircles","totemEffect","trails","worldParticles","targetEsp","hitParticles","hitColor","projectileImpact","trajectories","cosmeticWings","cosmeticHeadpiece","chinaHat","cosmeticMantle","cosmeticPet","roosterHat","crosshair","hitMarker","effectSounds");
 private final Modules.Module module;private final PreviewStage stage=new PreviewStage();private int page;private long born=System.nanoTime();private float yaw,zoom=1,pausedAge,speed=.25f;private boolean paused;private String status="Потяни модель мышью · колесо над сценой меняет расстояние";
 public static boolean supports(String key){return SUPPORTED.contains(key);}
 public EffectPreviewScreen(Screen parent,String key){this(parent,find(key));}
 public EffectPreviewScreen(Screen parent,Modules.Module module){super(parent,module.root().title());if(!supports(module.key()))throw new IllegalArgumentException(module.key());this.module=module;yaw=List.of("cosmeticWings","cosmeticMantle").contains(module.key())?.25f:(float)Math.PI+.2f;}
 private static Modules.Module find(String key){return List.of("effects","helpers","interface","theme").stream().flatMap(p->Modules.forPage(p).stream()).flatMap(s->s.modules().stream()).filter(m->m.key().equals(key)).findFirst().orElseThrow();}
 private float duration(){var s=FreeVisualsClient.CONFIG;return switch(module.key()){case "hitEffects"->(float)s.value("hitEffectLife")/1000;case "killEffects"->s.integer("killEffectStyle")==3?2:s.integer("killEffectStyle")==4?2.7f:(float)s.value("killEffectLife")/1000;case "jumpCircles"->(float)s.value("jumpLife")/1000;case "totemEffect"->(float)s.value("totemLife")/1000;case "projectileImpact"->.65f;default->5;};}
 private boolean transientEffect(){return List.of("hitEffects","killEffects","jumpCircles","totemEffect","projectileImpact").contains(module.key());}
 protected void paint(GlassRenderer r){var s=FreeVisualsClient.CONFIG;String key=module.key();float playback=transientEffect()?speed:1;float elapsed=paused?pausedAge:(System.nanoTime()-born)/1e9f*playback,duration=duration(),age=transientEffect()?elapsed%(duration+.4f):elapsed,t=age/duration;
  box(r,28,108,552,392);text(r,"ПРЕДПРОСМОТР",50,126,11,MUTED);if(transientEffect())button(r,"speed","Темп: "+speed+"×",402,120,156,27,()->{speed=speed==.25f?.5f:speed==.5f?1:.25f;born=System.nanoTime()-(long)(elapsed/speed*1e9);},true);text(r,"Изменения видны сразу · модуль можно оставить выключенным",50,149,11,MUTED);
  if(key.equals("effectSounds")){heading(r,"Настоящие записи звуков",50,214);button(r,"playHit","Прослушать удар",50,271,240,48,()->EffectSounds.play(false),true);button(r,"playKill","Прослушать убийство",308,271,250,48,()->EffectSounds.play(true),true);button(r,"importHit","Свой файл удара",50,342,240,42,()->importSound(0),true);button(r,"importKill","Свой файл убийства",308,342,250,42,()->importSound(1),true);}
  else if(key.equals("crosshair")||key.equals("hitMarker")){r.panel(ox+50,oy+178,508,304,16,0);r.projection(scale*4);if(key.equals("hitMarker"))Crosshair.draw(r,(ox+304)/4,(oy+330)/4,0xFF000000|s.integer("hitMarkerColor"));else Crosshair.preview(r,(ox+304)/4,(oy+330)/4,Math.min(1,(System.nanoTime()%3_000_000_000L)/2_000_000_000f));r.projection(scale);text(r,"Прицел увеличен в 4 раза для удобной настройки",70,443,12,MUTED);}
  else if(key.equals("killEffects")&&s.integer("killEffectStyle")==4){r.solid(ox+50,oy+178,508,304,16,0xFF25272A);float fade=Math.clamp(Math.min(age*8,(duration-age)*5),0,1);r.opacity(fade);r.itemIcon(KillOverlay.emoji(),ox+274,oy+390,60);r.opacity(1);text(r,"Тот же эмоджи, что в игре · снизу над хотбаром",70,199,12,MUTED);}
  else {int texture=stage.draw(key,age,Math.min(1,t),yaw,zoom);r.imageTexture(texture,ox+50,oy+178,508,304,16);slider("orbit",50,178,508,304,px->yaw=(float)(px-304)/508*(float)Math.PI*2);}
  if(transientEffect()){r.solid(ox+50,oy+490,508,2,1,0x22FFFFFF);r.solid(ox+50,oy+490,508*Math.min(1,t),2,1,accent());slider("time",50,484,508,16,px->{paused=true;pausedAge=(float)Math.clamp((px-50)/508,0,.999)*duration;});}
  button(r,"replay","Повторить",28,520,164,42,()->{born=System.nanoTime();pausedAge=0;},true);button(r,"pause",paused?"Продолжить":"Пауза",206,520,164,42,()->{if(paused)born=System.nanoTime()-(long)(pausedAge/playback*1e9);else pausedAge=elapsed;paused=!paused;},true);
  if(key.equals("killEffects"))button(r,"media","Папка роликов",384,520,196,42,()->minecraft.setScreen(new FeatureSettingsScreen(this,"killEffects")),true);
  else if(key.equals("totemEffect"))button(r,"importTotem","Свой звук тотема",384,520,196,42,()->importSound(-1),true);
  else button(r,"camera","Сбросить ракурс",384,520,196,42,()->{yaw=.25f;zoom=1;},true);
  text(r,r.fit(status,552,11),28,584,11,MUTED);
  toggle(r,key,module.root().title(),"Включение в игре",602,108,330);var options=module.options();page=Math.min(page,Math.max(0,(options.size()-1)/4));for(int i=0;i<4&&page*4+i<options.size();i++){var o=options.get(page*4+i);float y=194+i*80;
   switch(o.kind()){case TOGGLE->toggle(r,o.key(),o.title(),o.hint(),622,y,290);case RANGE->range(r,o.key(),622,y+4,290);case CHOICE->{text(r,o.title(),622,y,12,MUTED);button(r,o.key(),o.choices().get(s.integer(o.key())),622,y+23,290,39,()->{s.set(o.key(),(s.integer(o.key())+1)%o.choices().size());save();born=System.nanoTime();},true);}case COLOR->{text(r,o.title(),622,y,12,MUTED);button(r,o.key(),String.format("#%06X",s.integer(o.key())),622,y+23,290,39,()->minecraft.setScreen(new Color(this,o)),true);}}
  }
  button(r,"optionsPrev","Пред.",622,535,106,36,()->page=Math.max(0,page-1),page>0);text(r,(page+1)+" / "+Math.max(1,(options.size()+3)/4),748,546,11,MUTED);button(r,"optionsNext","След.",806,535,106,36,()->page++, (page+1)*4<options.size());
 }
 private void importSound(int kind){minecraft.setScreen(new FilePickerScreen(this,false,null,path->{status="Импортируем запись…";java.util.concurrent.CompletableFuture.supplyAsync(()->{try{return CustomSounds.importFile(path);}catch(Exception e){throw new java.util.concurrent.CompletionException(e);}}).whenComplete((sound,error)->minecraft.execute(()->{if(error!=null){status="Не удалось импортировать звук";return;}var s=FreeVisualsClient.CONFIG;if(kind<0){s.customTotemSound=sound.file();s.customTotemName=sound.name();s.set("totemSoundStyle",2);}else if(kind==0){s.customHitSound=sound.file();s.customHitName=sound.name();s.set("soundPack",3);}else{s.customKillSound=sound.file();s.customKillName=sound.name();s.set("soundPack",3);}save();status="Запись загружена: "+sound.name();}));},p->p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(ogg|wav|mp3|mp4)"),"Выбрать запись звука"));}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(mx>=50&&mx<558&&my>=178&&my<482){zoom=Math.clamp(zoom-(float)vertical*.08f,.7f,1.7f);return true;}page=Math.clamp(page-(int)Math.signum(vertical),0,Math.max(0,(module.options().size()-1)/4));return true;}
 @Override public void removed(){stage.close();super.removed();}
 private static final class Color extends VisualScreen {
  private final Option option;private String status="";
  Color(Screen parent,Option option){super(parent,option.title());this.option=option;fieldValue("hex",String.format("%06X",FreeVisualsClient.CONFIG.integer(option.key())),7);}
  protected void paint(GlassRenderer r){field(r,"hex","Цвет HEX / RGB",28,120,438);r.solid(ox+494,oy+120,438,220,22,0xFF000000|FreeVisualsClient.CONFIG.integer(option.key()));button(r,"apply","Применить HEX",28,232,438,44,()->{try{FreeVisualsClient.CONFIG.set(option.key(),Integer.parseInt(fields.get("hex").value.replace("#",""),16)&0xFFFFFF);save();status="Цвет применён";}catch(Exception e){status="Нужны 6 символов HEX";}},true);int[] colors={0xBD86FF,0xFFFFFF,0x86E3BA,0xF18EA3,0x82CFFC,0xF4CF77,0x252735,0xCBAEA1};for(int i=0;i<colors.length;i++){int value=colors[i];float x=28+i%4*118,y=365+i/4*94;r.solid(ox+x,oy+y,100,70,14,0xFF000000|value);hit("color"+i,x,y,100,70,()->{FreeVisualsClient.CONFIG.set(option.key(),value);fields.get("hex").value=String.format("%06X",value);save();},true);}text(r,status,28,569,13,MUTED);}
 }
}
