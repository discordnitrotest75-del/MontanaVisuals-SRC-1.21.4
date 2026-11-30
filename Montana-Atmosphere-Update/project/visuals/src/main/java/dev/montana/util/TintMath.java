package dev.montana.util;
/** Blend damage tint into RGB without changing skin alpha or texture coordinates. */
public final class TintMath {
 private TintMath(){}
 public static int blend(int original,int tint){
  int t=tint>>>24,inv=255-t;
  int r=(((original>>>16)&255)*inv+((tint>>>16)&255)*t+127)/255;
  int g=(((original>>>8)&255)*inv+((tint>>>8)&255)*t+127)/255;
  int b=((original&255)*inv+(tint&255)*t+127)/255;
  return (original&0xff000000)|(r<<16)|(g<<8)|b;
 }
}
