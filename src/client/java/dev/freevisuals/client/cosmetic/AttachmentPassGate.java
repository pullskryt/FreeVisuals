package dev.freevisuals.client.cosmetic;
import java.util.HashSet;import java.util.Set;
/** A shadow camera must never reserve an entity's once-per-frame attachment slot. */
public final class AttachmentPassGate {
 private final Set<Integer> captured=new HashSet<>();
 public void beginFrame(){captured.clear();}
 public boolean captured(int id){return captured.contains(id);}
 public boolean claim(int id,boolean shadowPass){return !shadowPass&&captured.add(id);}
}
