package dev.freevisuals.client.render;

import java.util.ArrayDeque;
import java.util.Deque;

/** Click timestamps for the Keystrokes CPS counters, fed by real mouse presses. */
public final class Clicks {
    private static final Deque<Long> LEFT=new ArrayDeque<>(),RIGHT=new ArrayDeque<>();

    public static void press(int button){
        if(button==0){count(true);LEFT.addLast(System.nanoTime());}
        else if(button==1){count(false);RIGHT.addLast(System.nanoTime());}
    }
    public static int count(boolean left){
        Deque<Long> deque=left?LEFT:RIGHT;long cutoff=System.nanoTime()-1_000_000_000L;
        while(!deque.isEmpty()&&deque.peekFirst()<cutoff)deque.pollFirst();
        return deque.size();
    }
    private Clicks(){}
}
