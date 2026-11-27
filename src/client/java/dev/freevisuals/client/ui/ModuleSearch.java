package dev.freevisuals.client.ui;

import dev.freevisuals.client.config.*;
import java.text.Normalizer;
import java.util.*;

/** Searches the whole catalog, including the settings hidden in RMB panels. */
public final class ModuleSearch {
    private static final Map<String,String> ALIASES=Map.ofEntries(
        Map.entry("zoom","зум приближение"),Map.entry("freelook","фрилук свободная камера"),
        Map.entry("motionBlurEnabled","моушен блюр размытие"),Map.entry("targetEsp","таргет есп нити кристаллы черная дыра"),
        Map.entry("musicPlayer","музыка плеер треки"),Map.entry("cosmeticPet","питомец кот робот призрак"),
        Map.entry("roosterHat","петушок петух шапка"),Map.entry("effectSounds","звуки удара убийства"),
        Map.entry("uiSounds","звуки клика интерфейса"),Map.entry("watermark","ватермарка"));
    public static String normalized(String value){return Normalizer.normalize(value,Normalizer.Form.NFKD).toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("\\p{M}+","").replaceAll("[^\\p{L}\\p{N}]+"," ").strip();}
    public static boolean matches(Modules.Module module,String query){
        String text=module.key()+" "+module.root().title()+" "+module.root().hint()+" "+ALIASES.getOrDefault(module.key(),"");
        for(var o:module.options())text+=" "+o.title()+" "+o.hint()+" "+String.join(" ",o.choices());
        String hay=normalized(text);
        for(String token:normalized(query).split(" +"))if(!hay.contains(token))return false;
        return true;
    }
    public static List<Modules.Section> results(String query){
        List<Modules.Section> out=new ArrayList<>();
        for(var page:Catalog.PAGES)for(var section:Modules.forPage(page.id())){
            var found=section.modules().stream().filter(m->matches(m,query)).toList();
            if(!found.isEmpty())out.add(new Modules.Section(page.title()+" / "+section.title(),found));
        }
        return List.copyOf(out);
    }
    private ModuleSearch(){}
}
