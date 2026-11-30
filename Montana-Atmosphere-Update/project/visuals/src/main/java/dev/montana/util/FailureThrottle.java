package dev.montana.util;
import java.util.LinkedHashMap;
/** Bounds repeated frame-error logging without hiding the first diagnostic. */
public final class FailureThrottle {
 private final int capacity;private final long interval;private final LinkedHashMap<String,Long> last=new LinkedHashMap<>();
 public FailureThrottle(int capacity,long interval){if(capacity<1||interval<1)throw new IllegalArgumentException();this.capacity=capacity;this.interval=interval;}
 public synchronized boolean allow(String key,long now){if(key==null)key="unknown";if(key.length()>128)key=key.substring(0,128);Long previous=last.get(key);if(previous!=null&&now-previous>=0&&now-previous<interval)return false;
  if(!last.containsKey(key)&&last.size()>=capacity)last.remove(last.keySet().iterator().next());last.put(key,now);return true;}
 public synchronized int size(){return last.size();}
}
