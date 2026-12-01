package dev.montana.render;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
/** Composited GIF frames (disposal-aware), scaled so all frames fit the memory budget, at most 1080p and 30 fps. */
final class GifFrames {
 record Result(BufferedImage[] images,int[] ends){}
 private static final int MAX_FRAMES=300,MIN_DELAY_MS=34;
 private GifFrames(){}
 static Result read(Path file,long budget)throws IOException{
  try(var in=ImageIO.createImageInputStream(file.toFile())){
   var readers=ImageIO.getImageReadersByFormatName("gif");if(!readers.hasNext())throw new IOException("No GIF reader");
   ImageReader r=readers.next();r.setInput(in,false);
   int n=Math.min(MAX_FRAMES,r.getNumImages(true));if(n<1)throw new IOException("Empty GIF");
   int sw=r.getWidth(0),sh=r.getHeight(0);
   var stream=r.getStreamMetadata();
   if(stream!=null){var lsd=child((IIOMetadataNode)stream.getAsTree("javax_imageio_gif_stream_1.0"),"LogicalScreenDescriptor");
    if(lsd!=null){sw=Math.max(sw,num(lsd,"logicalScreenWidth"));sh=Math.max(sh,num(lsd,"logicalScreenHeight"));}}
   double scale=Math.min(1,Math.min(Math.min(1920.0/sw,1080.0/sh),Math.sqrt(budget/4.0/n/((double)sw*sh))));
   int tw=Math.max(1,(int)(sw*scale)),th=Math.max(1,(int)(sh*scale));
   BufferedImage canvas=new BufferedImage(sw,sh,BufferedImage.TYPE_INT_ARGB);Graphics2D g=canvas.createGraphics();
   BufferedImage[] out=new BufferedImage[n];int[] ends=new int[n];int t=0;
   try{
    for(int i=0;i<n;i++){
     BufferedImage frame=r.read(i);var meta=(IIOMetadataNode)r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
     IIOMetadataNode desc=child(meta,"ImageDescriptor"),gce=child(meta,"GraphicControlExtension");
     int x=desc==null?0:num(desc,"imageLeftPosition"),y=desc==null?0:num(desc,"imageTopPosition");
     String disposal=gce==null?"none":gce.getAttribute("disposalMethod");
     BufferedImage before=disposal.equals("restoreToPrevious")?copy(canvas):null;
     g.setComposite(AlphaComposite.SrcOver);g.drawImage(frame,x,y,null);
     out[i]=fit(canvas,tw,th);if(out[i]==canvas)out[i]=copy(canvas);
     t+=Math.max(MIN_DELAY_MS,(gce==null?10:num(gce,"delayTime"))*10);ends[i]=t;
     if(disposal.equals("restoreToBackgroundColor")){g.setComposite(AlphaComposite.Clear);g.fillRect(x,y,frame.getWidth(),frame.getHeight());}
     else if(before!=null){g.setComposite(AlphaComposite.Src);g.drawImage(before,0,0,null);}
    }
   }finally{g.dispose();r.dispose();}
   return new Result(out,ends);
  }
 }
 /** Downscale to fit maxW x maxH keeping aspect; returns the source when it already fits. */
 static BufferedImage fit(BufferedImage src,int maxW,int maxH){
  double s=Math.min(1,Math.min((double)maxW/src.getWidth(),(double)maxH/src.getHeight()));if(s>=1)return src;
  int w=Math.max(1,(int)(src.getWidth()*s)),h=Math.max(1,(int)(src.getHeight()*s));
  BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);Graphics2D g=out.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(src,0,0,w,h,null);g.dispose();
  return out;
 }
 private static BufferedImage copy(BufferedImage src){
  BufferedImage out=new BufferedImage(src.getWidth(),src.getHeight(),BufferedImage.TYPE_INT_ARGB);Graphics2D g=out.createGraphics();g.drawImage(src,0,0,null);g.dispose();return out;
 }
 private static IIOMetadataNode child(IIOMetadataNode root,String name){
  for(var n=root.getFirstChild();n!=null;n=n.getNextSibling())if(n.getNodeName().equals(name))return (IIOMetadataNode)n;return null;
 }
 private static int num(IIOMetadataNode n,String attr){try{return Integer.parseInt(n.getAttribute(attr));}catch(NumberFormatException e){return 0;}}
}
