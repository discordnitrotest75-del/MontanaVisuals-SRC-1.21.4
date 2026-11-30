package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.util.Tracker;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import java.util.ArrayList;
public final class PvpSafe extends Module {
 public static PvpSafe I;final NumberSetting seconds=num("Период боя (сек)",3,60,1,15);
 public PvpSafe(){super("PvP Safe","Подтверждение выхода во время боя",Category.UTILITIES,"shield");I=this;}
 public static void register(){ScreenEvents.AFTER_INIT.register((client,screen,w,h)->{if(I==null||!I.isEnabled()||!(screen instanceof GameMenuScreen))return;var buttons=Screens.getButtons(screen);for(var b:new ArrayList<>(buttons)){if(!(b instanceof ButtonWidget orig)||!(b.getMessage().getContent() instanceof TranslatableTextContent t))continue;if(!t.getKey().equals("menu.disconnect")&&!t.getKey().equals("menu.returnToMenu"))continue;var replacement=ButtonWidget.builder(b.getMessage(),v->{if(System.currentTimeMillis()-Tracker.lastCombat<I.seconds.d()*1000)client.setScreen(new ConfirmScreen(yes->{if(yes)orig.onPress();else client.setScreen(screen);},Text.literal("Возможен бой"),Text.literal("Вы недавно участвовали в бою. Выйти?")));else orig.onPress();}).dimensions(b.getX(),b.getY(),b.getWidth(),b.getHeight()).build();buttons.remove(b);buttons.add(replacement);}});}
}
