package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.cosmetics.EmoteTimeline;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.lwjgl.glfw.GLFW;
/** Local F5 emotes. They never send position/animation packets to a server. */
public final class Emotes extends Module {
 public static Emotes I;
 private final ModeSetting dance=mode("Танец","Волна",dev.montana.cosmetics.EmoteCatalog.names());
 private final NumberSetting duration=num("Продолжительность",2,30,1,8),speed=num("Скорость",.5,2,.1,1);
 private final BoolSetting allowMovement=bool("Двигаться во время танца",true);
 private final BoolSetting hideHeld=bool("Скрывать предметы во время эмоции",true);
 private final BoolSetting thirdPerson=bool("Показывать от третьего лица",true);
 private final KeySetting wheelKey=key("Колесо эмоций",GLFW.GLFW_KEY_B);
 private final KeySetting playKey=key("Начать / остановить",GLFW.GLFW_KEY_H);
 private final float[] pose=new float[18];
 private final float[] oldBody=new float[9],newBody=new float[9],bodyDelta=new float[9],scratch=new float[9],attached=new float[6];
 private void attach(ModelPart part,float hx,float hy,float hz){dev.montana.cosmetics.RigMath.follow(bodyDelta,part.pivotX-hx,part.pivotY-hy,part.pivotZ-hz,part.pitch,part.yaw,part.roll,scratch,attached);part.pivotX=hx+attached[0];part.pivotY=hy+attached[1];part.pivotZ=hz+attached[2];part.pitch=attached[3];part.yaw=attached[4];part.roll=attached[5];}

 private long started;private net.minecraft.client.world.ClientWorld danceWorld;private net.minecraft.client.network.ClientPlayerEntity dancer;private Perspective previous;private boolean movedCamera;
 public Emotes(){super("Emotes","Локальные танцы в F5 · H начать/остановить · можно ходить и бегать",Category.COSMETICS,"sparkles");I=this;button("Начать танец",()->{setEnabled(true);MinecraftClient.getInstance().setScreen(null);start();});button("Остановить",this::stop);}
 public boolean isWheelKey(int key){return key==wheelKey.get();}
 public String selected(){return dance.get();} public boolean playing(){return started!=0&&isEnabled();}
 public static void choose(String value){var e=I;if(e==null)return;if(value.equals("Нет")){e.stop();return;}e.dance.set(value);e.setEnabled(true);MinecraftClient.getInstance().setScreen(null);e.start();}
 private void start(){var mc=MinecraftClient.getInstance();if(!isEnabled()||mc.player==null||mc.world==null||mc.player.isSpectator()||!mc.player.isOnGround()||mc.currentScreen!=null)return;stop();started=System.nanoTime();danceWorld=mc.world;dancer=mc.player;previous=mc.options.getPerspective();movedCamera=thirdPerson.on()&&previous==Perspective.FIRST_PERSON;if(movedCamera)mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);}
 public void stop(){var mc=MinecraftClient.getInstance();started=0;danceWorld=null;dancer=null;if(movedCamera&&mc.options.getPerspective()==Perspective.THIRD_PERSON_BACK)mc.options.setPerspective(previous);movedCamera=false;previous=null;}
 @Override public void onDisable(){stop();}
 @Override public boolean onKey(int key,int action){if(key==wheelKey.get()&&action==GLFW.GLFW_PRESS){MinecraftClient.getInstance().setScreen(new dev.montana.gui.EmoteWheelScreen());return true;}if(key==playKey.get()&&action==GLFW.GLFW_PRESS){if(playing())stop();else start();return true;}return false;}
 @Override public void onTick(){if(started==0)return;var mc=MinecraftClient.getInstance();var p=mc.player;
  if(p==null||mc.world==null||p!=dancer||mc.world!=danceWorld||mc.currentScreen!=null||!p.isOnGround()||p.isSpectator()||p.isSneaking()||p.hasVehicle()||p.isUsingItem()||p.hurtTime>0||p.handSwinging||(System.nanoTime()-started)/1e9>=duration.get()){stop();return;}
  var v=p.getVelocity();if(!allowMovement.on()&&v.x*v.x+v.z*v.z>.0009)stop();
 }
 public static void apply(PlayerEntityModel model,PlayerEntityRenderState state){var e=I;var mc=MinecraftClient.getInstance();if(e==null||!e.playing()||mc.player==null||state.id!=mc.player.getId()||state.invisible||state.spectator||mc.player!=e.dancer||mc.world!=e.danceWorld||!mc.player.isOnGround())return;
  float[] p=EmoteTimeline.sampleInto(e.dance.get(),(System.nanoTime()-e.started)/1e9,e.duration.get(),e.speed.f(),e.pose);
  // setAngles already prepared the correct classic/slim pivots, scales and walking pose.
  // Never reset those transforms: doing so detached layers and discarded locomotion.
  var velocity=mc.player.getVelocity();boolean moving=velocity.x*velocity.x+velocity.z*velocity.z>.0009;
  dev.montana.cosmetics.RigMath.rotation(model.body.pitch,model.body.yaw,model.body.roll,e.oldBody);
  // Bend about the hip line, not the neck. Vanilla arms/head are siblings, not body children.
  float hx=model.body.pivotX+e.oldBody[1]*12,hy=model.body.pivotY+e.oldBody[4]*12,hz=model.body.pivotZ+e.oldBody[7]*12;
  add(model.body,p,0,moving?.5f:1);
  dev.montana.cosmetics.RigMath.rotation(model.body.pitch,model.body.yaw,model.body.roll,e.newBody);
  dev.montana.cosmetics.RigMath.delta(e.newBody,e.oldBody,e.bodyDelta);
  model.body.pivotX=hx-e.newBody[1]*12;model.body.pivotY=hy-e.newBody[4]*12;model.body.pivotZ=hz-e.newBody[7]*12;
  // Dance in each joint's local coordinates, then carry that complete rotation with the torso.
  // Adding Euler channels after the torso transform rotated limbs in world axes instead.
  add(model.head,p,3,1);add(model.leftArm,p,6,1);add(model.rightArm,p,9,1);
  e.attach(model.head,hx,hy,hz);e.attach(model.leftArm,hx,hy,hz);e.attach(model.rightArm,hx,hy,hz);
  // Keep vanilla walking/running/jump legs; only add full footwork while stationary.
  add(model.leftLeg,p,12,moving?.12f:1);add(model.rightLeg,p,15,moving?.12f:1);
  // Clothing/hat are child nodes in 1.21.4 and inherit the parent exactly once.
 }
 public static boolean hideHeldItems(net.minecraft.client.render.entity.state.EntityRenderState state){var e=I;var p=MinecraftClient.getInstance().player;return e!=null&&e.playing()&&e.hideHeld.on()&&p!=null&&state instanceof PlayerEntityRenderState playerState&&playerState.id==p.getId();}
 private static float safe(float angle){return dev.montana.cosmetics.EmotePoseMath.angle(angle);}
 private static void add(ModelPart part,float[] p,int i,float weight){part.pitch=safe(part.pitch+safe(p[i])*weight);part.yaw=safe(part.yaw+safe(p[i+1])*weight);part.roll=safe(part.roll+safe(p[i+2])*weight);}
}
