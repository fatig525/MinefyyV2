package com.minefy;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.MathHelper;
import java.util.*;
/**
 * Lirik "3D" yang terpasang pada arah dunia (yaw/pitch) di langit: saat kamera berputar teks tetap di tempatnya,
 * berskala mengikuti FOV, dengan rotasi, ukuran, glow, bobbing, dan fade in/out per kata.
 */
public final class FloatingLyrics {
  private static final class Blob { String text; float yaw, pitch, scale, rot, delay; long born; long died = -1; }
  private static final float[][] SLOTS = {{-34, -16, 1.4f, -6, 0}, {-4, -24, 1.2f, 3, .14f}, {26, -14, 1.3f, -4, .28f}, {-22, -3, 2.3f, -5, .42f}, {16, -6, 1.0f, 3, .56f}, {-48, -8, 1.0f, 4, .7f}};
  private static final List<Blob> blobs = new ArrayList<>(); private static int lastLine = -2, lastTrack = -2;
  private static void spawn(String line, float camYaw, float camPitch, boolean anim) {
    long now = System.currentTimeMillis(); String[] w = line.split(" "); int n = Math.min(5, w.length); float per = w.length / (float) n;
    int base = (int) (now / 997) % 2;
    for (int i = 0; i < n; i++) {
      Blob b = new Blob(); b.text = String.join(" ", Arrays.copyOfRange(w, Math.round(i * per), Math.round((i + 1) * per)));
      float[] s = SLOTS[(i + base * 1) % SLOTS.length]; b.yaw = camYaw + s[0] * (base == 0 ? 1 : -1); b.pitch = MathHelper.clamp(camPitch + s[1], -48, -3);
      b.scale = s[2] * 2.1f; b.rot = (float) Math.toRadians(s[3]); b.delay = anim ? s[4] : 0; b.born = now; blobs.add(b);
    }
  }
  public static void render(DrawContext c, RenderTickCounter tick) {
    MusicPlayer p = MusicPlayer.I; MinecraftClient mc = MinecraftClient.getInstance(); Track t = p.track();
    if (!p.loaded || mc.player == null || !p.cfg.lyrics3d || !p.cfg.player || t == null) { blobs.clear(); lastLine = -2; return; }
    boolean anim = p.cfg.lyricsAnim; long now = System.currentTimeMillis(); float pt = tick.getTickProgress(false);
    float camYaw = mc.player.getYaw(pt), camPitch = mc.player.getPitch(pt);
    int li = t.lineAt(p.position(), p.cfg.autoSync); int tid = p.cur;
    if (li != lastLine || tid != lastTrack) {
      for (Blob b : blobs) if (b.died < 0) b.died = now;
      lastLine = li; lastTrack = tid; if (li >= 0 && p.playing) spawn(t.lineText(li), camYaw, camPitch, anim);
    }
    int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight(); float ppd = sh / (float) mc.options.getFov().getValue(); TextRenderer tr = mc.textRenderer;
    for (Iterator<Blob> it = blobs.iterator(); it.hasNext();) {
      Blob b = it.next(); float fadeIn = anim ? MathHelper.clamp(((now - b.born) / 1000f - b.delay) / .8f, 0, 1) : 1f;
      float fadeOut = b.died < 0 ? 1f : 1f - MathHelper.clamp((now - b.died) / (anim ? 700f : 1f), 0, 1); if (b.died >= 0 && fadeOut <= 0) { it.remove(); continue; }
      float a = fadeIn * fadeIn * (3 - 2 * fadeIn) * fadeOut; if (a <= .03f) continue;
      float dx = MathHelper.wrapDegrees(b.yaw - camYaw), dy = b.pitch - camPitch; float sx = sw / 2f + dx * ppd, sy = sh / 2f + dy * ppd;
      if (sx < -120 || sx > sw + 120 || sy < -40 || sy > sh + 40) continue;
      float bob = anim ? (float) Math.sin(now / 1100.0 + b.yaw) * 3f : 0, rise = anim ? (1 - fadeIn) * 8 - (1 - fadeOut) * 6 : 0, sc = b.scale * (1 + (1 - fadeOut) * .06f);
      c.getMatrices().pushMatrix(); c.getMatrices().translate(sx, sy + bob + rise); c.getMatrices().rotate(b.rot); c.getMatrices().scale(sc, sc);
      int w = tr.getWidth(b.text), x = -w / 2, y = -4;
      for (int g = 1; g <= 3; g++) { int ga = (int) (a * 22 / g); for (int[] o : new int[][]{{g, 0}, {-g, 0}, {0, g}, {0, -g}}) if (ga > 4) c.drawText(tr, b.text, x + o[0], y + o[1], Glass.argb(ga, 0xFFFFFF), false); }
      c.drawText(tr, b.text, x, y, Glass.argb((int) (a * 255), 0xFFFFFF), true);
      c.getMatrices().popMatrix();
    }
  }
}
