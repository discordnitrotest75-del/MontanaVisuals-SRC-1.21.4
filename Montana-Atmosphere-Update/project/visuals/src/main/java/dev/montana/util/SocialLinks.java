package dev.montana.util;
public final class SocialLinks {
 private SocialLinks(){}
 public static final String TELEGRAM="https://t.me/montanavisuals";
 /** Invoked only by an explicit button click; never on startup. */
 public static void openTelegram(){try{net.minecraft.util.Util.getOperatingSystem().open(TELEGRAM);}catch(Exception e){var mc=net.minecraft.client.MinecraftClient.getInstance();if(mc.keyboard!=null)mc.keyboard.setClipboard(TELEGRAM);}}
}
