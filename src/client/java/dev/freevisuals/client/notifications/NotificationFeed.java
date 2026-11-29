package dev.freevisuals.client.notifications;

import java.util.*;

/** Bounded event history and visible-time queue. No Minecraft, rendering or IO dependencies. */
public final class NotificationFeed {
    public enum Type { INFO,SUCCESS,WARNING,ERROR,INVITE,TURN }
    public enum Channel { SYSTEM,MODULE,ROOM,UNO,AUCTION,MEDIA,PLAYER }
    public enum Action { NONE,UNO,HISTORY }
    public record Entry(long id,Type type,Channel channel,String title,String body,Action action,long created,long updated,int count,boolean read,int sound) {}
    public record Toast(Entry entry,long shown) {}
    private final LinkedHashMap<Long,Entry> history=new LinkedHashMap<>();
    private final Deque<Long> waiting=new ArrayDeque<>();
    private final LinkedHashMap<Long,Long> visible=new LinkedHashMap<>();
    private long nextId;
    public synchronized Entry post(Type type,Channel channel,String title,String body,Action action,long now,boolean show){
        return post(type,channel,title,body,action,now,show,-1);
    }
    public synchronized Entry post(Type type,Channel channel,String title,String body,Action action,long now,boolean show,int sound){
        title=clean(title,100);body=clean(body,400);if(title.isBlank())title="FreeVisuals";
        Entry same=null;for(var e:history.values())if(e.type==type&&e.channel==channel&&e.title.equals(title)&&e.body.equals(body)&&now-e.updated<=2_000_000_000L)same=e;
        if(same!=null){var updated=new Entry(same.id,type,channel,title,body,action,same.created,now,same.count+1,false,sound);history.put(same.id,updated);return updated;}
        var entry=new Entry(++nextId,type,channel,title,body,action,now,now,1,false,sound);history.put(entry.id,entry);
        while(history.size()>100){Long id=history.keySet().iterator().next();history.remove(id);waiting.remove(id);visible.remove(id);}
        if(show){if(waiting.size()>=24)waiting.removeFirst();waiting.addLast(entry.id);}return entry;
    }
    public synchronized List<Entry> advance(long now,long duration){return advance(now,duration,3);}
    public synchronized List<Entry> advance(long now,long duration,int slots){
        slots=Math.clamp(slots,1,3);while(visible.size()>slots){Long id=null;for(Long next:visible.keySet())id=next;visible.remove(id);waiting.addFirst(id);}
        visible.entrySet().removeIf(e->now-e.getValue()>=duration||!history.containsKey(e.getKey()));var started=new ArrayList<Entry>();
        var ordered=new ArrayList<>(waiting);ordered.sort(Comparator.comparingInt((Long id)->priority(history.get(id))).reversed());waiting.clear();waiting.addAll(ordered);
        while(visible.size()>=slots&&!waiting.isEmpty()){Long urgent=waiting.peekFirst();Long lowest=visible.keySet().stream().min(Comparator.comparingInt(id->priority(history.get(id)))).orElseThrow();if(priority(history.get(urgent))<=priority(history.get(lowest)))break;waiting.removeFirst();visible.remove(lowest);waiting.addLast(lowest);visible.put(urgent,now);started.add(history.get(urgent));}
        while(visible.size()<slots&&!waiting.isEmpty()){Long id=waiting.removeFirst();var e=history.get(id);if(e==null)continue;visible.put(id,now);started.add(e);}return List.copyOf(started);
    }
    private static int priority(Entry e){if(e==null)return -1;if(e.type==Type.ERROR)return 5;if(e.channel==Channel.PLAYER||e.type==Type.INVITE)return 4;if(e.type==Type.TURN||e.type==Type.WARNING)return 3;if(e.type==Type.SUCCESS)return 1;return 0;}
    public synchronized List<Toast> toasts(){return visible.entrySet().stream().map(e->new Toast(history.get(e.getKey()),e.getValue())).filter(t->t.entry!=null).toList();}
    public synchronized List<Entry> history(){var list=new ArrayList<>(history.values());Collections.reverse(list);return List.copyOf(list);}
    public synchronized int unread(){return (int)history.values().stream().filter(e->!e.read).count();}
    public synchronized void markRead(){history.replaceAll((id,e)->new Entry(e.id,e.type,e.channel,e.title,e.body,e.action,e.created,e.updated,e.count,true,e.sound));}
    public synchronized void dismiss(long id){visible.remove(id);waiting.remove(id);var e=history.get(id);if(e!=null)history.put(id,new Entry(e.id,e.type,e.channel,e.title,e.body,e.action,e.created,e.updated,e.count,true,e.sound));}
    public synchronized void hide(){waiting.clear();visible.clear();}
    public synchronized void clear(){history.clear();hide();}
    private static String clean(String value,int max){if(value==null)return "";return value.codePoints().filter(c->!Character.isISOControl(c)).limit(max).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString().strip();}
}
