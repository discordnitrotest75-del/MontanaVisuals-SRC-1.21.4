package dev.montana.util;
/** Оценка TPS по интервалам пакетов времени (обычно раз в 20 игровых тиков). */
public final class Tps {
 private static long previous;private static float value=20f;
 public static void update(){long now=System.nanoTime();if(previous!=0){double seconds=(now-previous)/1e9;if(seconds>.25&&seconds<30){float sample=(float)Math.min(20,20/seconds);value=value*.75f+sample*.25f;}}previous=now;}
 public static float value(){return value;}
}
