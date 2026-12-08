package com.minefy;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
/** Versi AMAN (stub): dipakai bila build tekstur gagal. Cover memakai pixel-art 32x32 dan lirik memakai font Minecraft. */
public final class TexBackend {
  public static final boolean AVAILABLE = false;
  public static Identifier create(String key, byte[] png) { return null; }
  public static void destroy(Identifier id) {}
  public static void draw(DrawContext c, Identifier id, int x, int y, int u, int v, int w, int h, int tw, int th, int argb) {}
}
