package com.minefy;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import java.util.*;
/**
 * Lirik di dunia Minecraft. Mode: Floating (menempel di layar, selalu terlihat) atau Sky (menempel pada arah dunia di langit).
 * Animasi: Appear, Word by word (mengikuti waktu kata), Fade, Rise, Typed. Warna: 22 tema gradien. Efek: Glow/Outline/Shadow/Halo.
 */
public final class FloatingLyrics {
  public static final String[] MODES = {"Floating", "Sky"}, ANIMS = {"Appear", "Word by word", "Fade", "Rise", "Typed"}, FX = {"Glow", "Outline", "Shadow", "Halo"},
    THEME_NAMES = {"Neon Pink", "Ice Blue", "Sunset", "Matrix", "Lavender", "Ocean", "Fire", "Sakura", "Galaxy", "Gold", "Vaporwave", "Toxic", "Blood Moon", "Aurora", "Candy", "Midnight", "Minecraft", "Minecraft Gold", "Enchanted", "Nether", "Black", "Black & White"};
  private static final int[][] STOPS = {{0xFF3FA4, 0xFF8AD8}, {0xBFE9FF, 0x7FC8FF}, {0xFFD27F, 0xFF7A5C, 0xE0457B}, {0x00FF41, 0x00A82B}, {0xE6D5FF, 0xB8A1F0}, {0x5EE7DF, 0x3A7BD5}, {0xFFE259, 0xFF8C00, 0xE52D27}, {0xFFE3EC, 0xFFB7C5},
    {0x8FA8FF, 0xB07CFF, 0xFF7ED1}, {0xFFF2A8, 0xFFC83D, 0xD9962B}, {0xFF71CE, 0x01CDFE, 0x05FFA1}, {0xCCFF00, 0x39FF14}, {0xFF4D4D, 0x9B0000}, {0x5CFFB1, 0x5CC8FF, 0xB28DFF}, {0xFF9AD5, 0x9AF0FF, 0xFFF59A}, {0x9FB1FF, 0x4F63C9},
    {0x7CFC00, 0x00AA00}, {0xFFAA00, 0xFFFF55}, {0xC79BFF, 0x7A4DFF, 0xD9B8FF}, {0xFF8A3D, 0xE0392B, 0x8A1111}, {0x101010, 0x303030}, {0xFFFFFF, 0x202020}};
  private static final class Blob { String text; boolean screen, whole; float yaw, pitch, scale, rot, delay, t0, t1 = 1f; long born, died = -1; double ls, le, startAt; float[] ws; }
  private static final float[][] SLOTS = {{-34, -16, 1.4f, -6}, {-4, -24, 1.2f, 3}, {26, -14, 1.3f, -4}, {-22, -3, 2.3f, -5}, {16, -6, 1.0f, 3}, {-48, -8, 1.0f, 4}};
  private static final List<Blob> blobs = new ArrayList<>(); private static int lastLine = -2, lastTrack = -2;
  public static int color(int theme, float t) { int[] s = STOPS[Math.floorMod(theme, STOPS.length)]; if (s.length == 1) return s[0]; float f = MathHelper.clamp(t, 0f, 1f) * (s.length - 1); int i = Math.min(s.length - 2, (int) f); return Glass.mix(s[i], s[i + 1], f - i); }
  private static int contrast(int rgb) { int lum = ((rgb >> 16 & 255) * 299 + (rgb >> 8 & 255) * 587 + (rgb & 255) * 114) / 1000; return lum < 110 ? 0xF2F4F8 : 0x0C1016; }
  static int wd(TextRenderer tr, String s, boolean bold) { return bold ? tr.getWidth(Text.literal(s).formatted(Formatting.BOLD)) : tr.getWidth(s); }
  private static void raw(DrawContext c, TextRenderer tr, String s, int x, int y, int rgb, int a, boolean bold) {
    if (a <= 4 || s.isEmpty()) return; int col = Glass.argb(a, rgb); if (bold) c.drawText(tr, Text.literal(s).formatted(Formatting.BOLD), x, y, col, false); else c.drawText(tr, s, x, y, col, false);
  }
  private static void layers(DrawContext c, TextRenderer tr, String s, int x, int y, int rgb, int a, Config g) {
    boolean b = g.lyricBold; int dk = contrast(rgb);
    switch (g.lyricFx) {
      case 1 -> { for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) raw(c, tr, s, x + dx, y + dy, dk, (int) (a * .9f), b); }
      case 2 -> { raw(c, tr, s, x + 2, y + 2, dk, (int) (a * .5f), b); raw(c, tr, s, x + 1, y + 1, dk, (int) (a * .3f), b); }
      case 3 -> { int[][] o = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}}; for (int[] d : o) raw(c, tr, s, x + d[0], y + d[1], rgb, (int) (a * .10f), b); }
      default -> { int[][] o = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}; for (int[] d : o) raw(c, tr, s, x + d[0], y + d[1], rgb, (int) (a * .14f), b); raw(c, tr, s, x + 1, y + 1, dk, (int) (a * .3f), b); }
    }
  }
  /** Gambar teks dengan warna tema; t0..t1 = bagian gradien yang dipakai string ini. */
  static void put(DrawContext c, TextRenderer tr, String s, int x, int y, float t0, float t1, int a, Config g) {
    if (s.isEmpty() || a <= 4) return; boolean b = g.lyricBold; int th = g.lyricTheme; layers(c, tr, s, x, y, color(th, (t0 + t1) / 2), a, g);
    int n = s.length(); if (STOPS[Math.floorMod(th, STOPS.length)].length == 1 || n == 1) { raw(c, tr, s, x, y, color(th, t0), a, b); return; }
    int cx = x; for (int i = 0; i < n; i++) { String ch = s.substring(i, i + 1); raw(c, tr, ch, cx, y, color(th, t0 + (t1 - t0) * i / n), a, b); cx += wd(tr, ch, b); }
  }
  static double wordStart(int idx, int len, double ls, double le, float[] ws) { if (ws != null && idx < ws.length) return ls + ws[idx]; return ls + Math.max(.6, le - ls - .3) * idx / Math.max(1, len); }
  /** Menggambar satu baris terpusat di (0,0) lokal. */
  static void drawLine(DrawContext c, TextRenderer tr, String s, int anim, float age, double pos, double ls, double le, float[] ws, int a, float t0, float t1, Config g) {
    int len = s.length(); if (len == 0 || a <= 4) return; boolean b = g.lyricBold; int w = wd(tr, s, b), x0 = -w / 2, y = -4;
    switch (anim) {
      case 4 -> {
        float pr = (float) MathHelper.clamp((pos - ls) / Math.max(.6, (le - ls) * .75), 0, 1); int n = Math.round(len * pr); String sub = s.substring(0, n);
        put(c, tr, sub, x0, y, 0f, n / (float) len, a, g); if (pr < 1f || (System.currentTimeMillis() / 450) % 2 == 0) put(c, tr, "|", x0 + wd(tr, sub, b), y, n / (float) len, n / (float) len, a, g);
      }
      case 3 -> { int cx = x0; for (int i = 0; i < len; i++) { String ch = s.substring(i, i + 1); float t = MathHelper.clamp((age - i * .03f) / .3f, 0f, 1f); put(c, tr, ch, cx, y + Math.round((1 - t) * 8), i / (float) len, (i + 1) / (float) len, (int) (a * t), g); cx += wd(tr, ch, b); } }
      case 1 -> {
        int cx = x0, i = 0;
        while (i < len) {
          int j = i; while (j < len && s.charAt(j) != ' ') j++; String word = s.substring(i, j); float v = (float) MathHelper.clamp((pos - wordStart(i, len, ls, le, ws)) / .2, 0, 1);
          put(c, tr, word, cx, y + Math.round((1 - v) * 5), i / (float) len, j / (float) len, (int) (a * v), g); cx += wd(tr, word, b); if (j < len) cx += wd(tr, " ", b); i = j + 1;
        }
      }
      default -> put(c, tr, s, x0, y, t0, t1, a, g);
    }
  }
  private static void spawn(String line, Config g, int anim, float camYaw, float camPitch, double ls, double le, float[] ws) {
    long now = System.currentTimeMillis(); int len = line.length(); if (len == 0) return;
    if (g.lyricMode == 0 || anim == 4) {
      Blob b = new Blob(); b.text = line; b.whole = true; b.screen = g.lyricMode == 0; b.yaw = camYaw; b.pitch = MathHelper.clamp(camPitch - 14, -48, -3); b.scale = 2.4f; b.rot = b.screen ? 0 : (float) Math.toRadians((now / 997 % 2 == 0) ? -2 : 2); b.born = now; b.ls = ls; b.le = le; b.ws = ws; blobs.add(b); return;
    }
    String[] w = line.split(" "); int n = Math.min(6, w.length); float per = w.length / (float) n; int base = (int) (now / 997) % 2; float spread = g.lyricDist / 100f; int[] cs = new int[w.length]; int ci = 0; for (int i = 0; i < w.length; i++) { cs[i] = ci; ci += w[i].length() + 1; }
    for (int i = 0; i < n; i++) {
      int a = Math.round(i * per), e = Math.round((i + 1) * per); if (a >= e) continue; String txt = String.join(" ", Arrays.copyOfRange(w, a, e)); float[] s = SLOTS[(i + base) % SLOTS.length];
      Blob b = new Blob(); b.text = txt; b.yaw = camYaw + s[0] * spread * (base == 0 ? 1 : -1); b.pitch = MathHelper.clamp(camPitch + s[1] * spread, -48, -3); b.scale = s[2] * 2.1f; b.rot = (float) Math.toRadians(s[3]); b.born = now; b.delay = i * .09f;
      b.startAt = wordStart(cs[a], len, ls, le, ws); b.t0 = cs[a] / (float) len; b.t1 = Math.min(1f, (cs[a] + txt.length()) / (float) len); blobs.add(b);
    }
  }
  public static void render(DrawContext c, RenderTickCounter tick) {
    MusicPlayer p = MusicPlayer.I; MinecraftClient mc = MinecraftClient.getInstance(); Track t = p.track(); Config g = p.cfg;
    if (!p.loaded || mc.player == null || !g.lyrics3d || !g.player || t == null) { blobs.clear(); lastLine = -2; return; }
    boolean eff = g.lyricsAnim; int anim = eff ? g.lyricAnimType : 0; long now = System.currentTimeMillis(); float pt = tick.getTickProgress(false); float camYaw = mc.player.getYaw(pt), camPitch = mc.player.getPitch(pt);
    double pos = p.position(); int li = t.lineAt(pos, g.autoSync), tid = System.identityHashCode(t);
    if (li != lastLine || tid != lastTrack) {
      for (Blob b : blobs) if (b.died < 0) b.died = now; lastLine = li; lastTrack = tid;
      if (li >= 0 && p.playing) {
        List<Track.Line> L = t.lyrics; double ls, le; float[] ws = null;
        if (g.autoSync && li < L.size()) { ls = L.get(li).time(); le = li + 1 < L.size() ? L.get(li + 1).time() : ls + 4; ws = L.get(li).ws(); } else { ls = Math.floor(pos / 5) * 5; le = ls + 5; }
        spawn(t.lineText(li), g, anim, camYaw, camPitch, ls, le, ws);
      }
    }
    int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight(); float ppd = sh / (float) mc.options.getFov().getValue(), size = g.lyricSize / 100f, opac = g.lyricOpacity / 100f; TextRenderer tr = mc.textRenderer;
    for (Iterator<Blob> it = blobs.iterator(); it.hasNext();) {
      Blob b = it.next(); float age = (now - b.born) / 1000f, fi;
      if (!eff) fi = 1f; else if (b.whole) fi = MathHelper.clamp(age / (anim == 2 ? .7f : .18f), 0f, 1f);
      else if (anim == 1) fi = (float) MathHelper.clamp((pos - b.startAt) / .2, 0, 1); else if (anim == 0) fi = MathHelper.clamp(age / .12f, 0f, 1f); else if (anim == 3) fi = MathHelper.clamp((age - b.delay) / .5f, 0f, 1f); else fi = MathHelper.clamp((age - b.delay) / .7f, 0f, 1f);
      float fo = b.died < 0 ? 1f : 1f - MathHelper.clamp((now - b.died) / (eff ? 600f : 1f), 0f, 1f); if (b.died >= 0 && fo <= 0f) { it.remove(); continue; }
      int alpha = (int) (255 * fi * fi * (3 - 2 * fi) * fo * opac); if (alpha <= 4) continue;
      float sx, sy; if (b.screen) { sx = sw / 2f; sy = sh * (0.12f + 0.18f * g.lyricDist / 100f); } else { float dx = MathHelper.wrapDegrees(b.yaw - camYaw), dy = b.pitch - camPitch; sx = sw / 2f + dx * ppd; sy = sh / 2f + dy * ppd; if (sx < -140 || sx > sw + 140 || sy < -40 || sy > sh + 40) continue; }
      float bob = eff ? (float) Math.sin(now / 1100.0 + b.yaw) * (b.screen ? 2f : 3f) : 0f, rise = eff && !b.whole && anim != 1 ? (1 - fi) * 14 : (eff && !b.whole ? (1 - fi) * 5 : 0f) - (eff ? (1 - fo) * 6 : 0f);
      float sc = b.scale * size * (1 + (1 - fo) * .06f); if (b.whole) sc = Math.min(sc, sw * .92f / Math.max(1, wd(tr, b.text, g.lyricBold)));
      c.getMatrices().pushMatrix(); c.getMatrices().translate(sx, sy + bob + rise); c.getMatrices().rotate(b.rot); c.getMatrices().scale(sc, sc);
      if (b.whole) drawLine(c, tr, b.text, anim, age, pos, b.ls, b.le, b.ws, alpha, 0f, 1f, g); else drawLine(c, tr, b.text, 0, age, pos, b.ls, b.le, null, alpha, b.t0, b.t1, g);
      c.getMatrices().popMatrix();
    }
  }
  /** Pratinjau animasi untuk halaman LYRICS/STYLE (berulang tiap ~5 detik). cx,cy = pusat teks di koordinat lokal panel. */
  public static void preview(DrawContext c, TextRenderer tr, String text, int anim, int cx, int cy, float scale, int a) {
    Config g = MusicPlayer.I.cfg; float age = (System.currentTimeMillis() % 5200) / 1000f; float f = anim == 2 ? MathHelper.clamp(age / .7f, 0f, 1f) : (anim == 0 ? MathHelper.clamp(age / .12f, 0f, 1f) : 1f); if (age > 4.7f) f *= MathHelper.clamp((5.2f - age) / .5f, 0f, 1f);
    c.getMatrices().pushMatrix(); c.getMatrices().translate(cx, cy); c.getMatrices().scale(scale, scale); drawLine(c, tr, text, anim, age, age, 0, 4.2, null, (int) (a * f * g.lyricOpacity / 100f), 0f, 1f, g); c.getMatrices().popMatrix();
  }
}
