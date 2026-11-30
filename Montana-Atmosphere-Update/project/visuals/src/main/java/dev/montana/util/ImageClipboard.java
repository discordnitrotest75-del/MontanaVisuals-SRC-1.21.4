package dev.montana.util;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
/** Desktop image clipboard only. No background capture, network or clipboard reads. */
public final class ImageClipboard {
 private ImageClipboard(){}
 public static boolean copy(Path png) throws IOException {
  if(GraphicsEnvironment.isHeadless())return false;
  BufferedImage image=ImageIO.read(png.toFile());if(image==null)throw new IOException("Cannot decode saved screenshot");
  Transferable value=new Transferable(){
   public DataFlavor[] getTransferDataFlavors(){return new DataFlavor[]{DataFlavor.imageFlavor};}
   public boolean isDataFlavorSupported(DataFlavor flavor){return DataFlavor.imageFlavor.equals(flavor);}
   public Object getTransferData(DataFlavor flavor)throws UnsupportedFlavorException{if(!isDataFlavorSupported(flavor))throw new UnsupportedFlavorException(flavor);return image;}
  };
  for(int attempt=0;attempt<8;attempt++){
   try{Toolkit.getDefaultToolkit().getSystemClipboard().setContents(value,null);return true;}
   catch(IllegalStateException busy){try{Thread.sleep(50);}catch(InterruptedException e){Thread.currentThread().interrupt();return false;}}
   catch(SecurityException|AWTError unavailable){return false;}
  }
  return false;
 }
}
