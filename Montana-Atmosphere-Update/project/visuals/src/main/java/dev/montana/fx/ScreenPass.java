package dev.montana.fx;
import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.render.Shaders;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.render.*;
import org.joml.Matrix4f;
import java.util.function.Consumer;

/** Fullscreen pass. FBO texture coordinates are vertically inverted for GUI projection. */
public final class ScreenPass {
 private ScreenPass(){}
 public static void draw(int texture,ShaderProgramKey key,Consumer<ShaderProgram> uniforms){
  RenderSystem.backupProjectionMatrix();RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0,1,1,0,-1,1),ProjectionType.ORTHOGRAPHIC);
  var mv=RenderSystem.getModelViewStack();mv.pushMatrix();mv.identity();
  try{
   RenderSystem.disableDepthTest();RenderSystem.depthMask(false);RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderTexture(0,texture);
   var p=Shaders.use(key);uniforms.accept(p);
   BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
   b.vertex(0,0,0).texture(0,1).color(-1);b.vertex(0,1,0).texture(0,0).color(-1);b.vertex(1,1,0).texture(1,0).color(-1);b.vertex(1,0,0).texture(1,1).color(-1);BufferRenderer.drawWithGlobalProgram(b.end());
  }finally{mv.popMatrix();RenderSystem.restoreProjectionMatrix();RenderSystem.depthMask(true);RenderSystem.enableDepthTest();RenderSystem.enableCull();}
 }
}
