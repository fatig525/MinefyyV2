package com.minefy;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import java.io.ByteArrayInputStream;
/** Versi NYATA: mengunggah PNG sebagai tekstur dinamis dan menggambarnya (cover HD + font TTF). */
public final class TexBackend {
  public static final boolean AVAILABLE = true; private static int n;
  public static Identifier create(String key, byte[] png) {
    try {
      NativeImage img = NativeImage.read(new ByteArrayInputStream(png)); Identifier id = Identifier.of("minefy", "dyn/" + key + "_" + (n++));
      MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "minefy " + key, img)); return id;
    } catch (Throwable e) { MinefyClient.LOG.warn("Tekstur gagal dibuat: {}", e.toString()); return null; }
  }
  public static void destroy(Identifier id) { try { MinecraftClient.getInstance().getTextureManager().destroyTexture(id); } catch (Throwable ignored) {} }
  public static void draw(DrawContext c, Identifier id, int x, int y, int u, int v, int w, int h, int tw, int th, int argb) { c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, (float) u, (float) v, w, h, tw, th, argb); }
}
