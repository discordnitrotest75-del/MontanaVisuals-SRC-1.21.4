package dev.montana.fx;
/** Maintains visible pattern contrast for old configs whose two colours were both white. */
public final class PatternPalette {
 private PatternPalette(){}
 public static int secondary(int first,int second,boolean readable){
  if(!readable)return second;
  int r=(first>>16)&255,g=(first>>8)&255,b=first&255;
  int dr=r-((second>>16)&255),dg=g-((second>>8)&255),db=b-(second&255);
  if(dr*dr+dg*dg+db*db>=48*48)return second;
  return (second&0xff000000)|((r*299+g*587+b*114>128000)?0x17335c:0xc4e9ff);
 }
}
