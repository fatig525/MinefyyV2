package com.minefy;
import net.minecraft.client.gui.DrawContext;
/** Helper gambar Liquid Glass: rounded rect, border tipis, highlight spekular, ikon vektor sederhana. */
public final class Glass {
  public static float frost = .6f;
  public static int argb(int a, int rgb) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }
  public static int mix(int a, int b, float t) { int r = (int)(((a>>16&255)*(1-t))+((b>>16&255)*t)), g = (int)(((a>>8&255)*(1-t))+((b>>8&255)*t)), bl = (int)(((a&255)*(1-t))+((b&255)*t)); return r<<16|g<<8|bl; }
  static int inset(int dy, int h, int r) { int d = dy < r ? r - dy : (dy >= h - r ? dy - (h - r - 1) : 0); return d <= 0 ? 0 : r - (int) Math.round(Math.sqrt(Math.max(0, r * r - (d - 0.5) * (d - 0.5)))); }
  public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) { r = Math.min(r, Math.min(w, h) / 2); for (int i = 0; i < h; i++) { int n = inset(i, h, r); c.fill(x + n, y + i, x + w - n, y + i + 1, color); } }
  public static void rrectGradient(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) { r = Math.min(r, Math.min(w, h) / 2); for (int i = 0; i < h; i++) { int n = inset(i, h, r); c.fill(x + n, y + i, x + w - n, y + i + 1, 0xFF000000 | mix(top, bottom, i / (float) h)); } }
  /** Panel kaca: bayangan lembut, badan smoke-grey transparan, kilau atas, border putih tipis. */
  public static void glass(DrawContext c, int x, int y, int w, int h, int r, float alpha) {
    for (int s = 6; s >= 1; s -= 2) rrect(c, x - s + 1, y - s + 5, w + 2 * s - 2, h + 2 * s - 2, r + s, argb((int) (10 * alpha), 0x0A0E16));
    int rr = Math.min(r, Math.min(w, h) / 2);
    for (int i = 0; i < h; i++) {
      int n = inset(i, h, rr); float t = i / (float) h;
      c.fill(x + n, y + i, x + w - n, y + i + 1, argb((int) (((100 + 110 * frost) - 44 * t) * alpha), 0x383E48));
      if (t < .45f) c.fill(x + n, y + i, x + w - n, y + i + 1, argb((int) ((46 * (1 - t / .45f)) * alpha), 0xFFFFFF));
      int pn = i > 0 ? inset(i - 1, h, rr) : n, nn = i < h - 1 ? inset(i + 1, h, rr) : n, edge = Math.max(1, Math.max(pn - n, nn - n));
      int bc = argb((int) ((i < h / 2 ? 120 : 55) * alpha), 0xFFFFFF);
      if (i == 0 || i == h - 1) c.fill(x + n, y + i, x + w - n, y + i + 1, bc);
      else { c.fill(x + n, y + i, x + n + edge, y + i + 1, bc); c.fill(x + w - n - edge, y + i, x + w - n, y + i + 1, bc); }
    }
  }
  public static void tri(DrawContext c, int x, int cy, int w, int h, boolean right, int col) { for (int i = 0; i < w; i++) { int half = (int) (h / 2f * (1 - i / (float) w)); int px = right ? x + i : x + w - 1 - i; c.fill(px, cy - half, px + 1, cy + half + 1, col); } }
  public static void play(DrawContext c, int cx, int cy, int s, int col) { tri(c, cx - s / 3, cy, s * 2 / 3 + 1, s, true, col); }
  public static void pause(DrawContext c, int cx, int cy, int s, int col) { int w = Math.max(2, s / 4); c.fill(cx - w - 1, cy - s / 2, cx - 1, cy + s / 2, col); c.fill(cx + 1, cy - s / 2, cx + w + 1, cy + s / 2, col); }
  public static void next(DrawContext c, int cx, int cy, int s, int col) { tri(c, cx - s / 2, cy, s / 2, s, true, col); tri(c, cx, cy, s / 2, s, true, col); }
  public static void prev(DrawContext c, int cx, int cy, int s, int col) { tri(c, cx - s / 2, cy, s / 2, s, false, col); tri(c, cx, cy, s / 2, s, false, col); }
  public static void shuffle(DrawContext c, int cx, int cy, int col) { for (int i = -4; i <= 4; i++) { c.fill(cx + i, cy + i / 2 - 1, cx + i + 1, cy + i / 2, col); c.fill(cx + i, cy - i / 2, cx + i + 1, cy - i / 2 + 1, col); } }
  public static void repeat(DrawContext c, int cx, int cy, int col) { c.fill(cx - 5, cy - 3, cx + 5, cy - 2, col); c.fill(cx - 5, cy + 2, cx + 5, cy + 3, col); c.fill(cx - 5, cy - 3, cx - 4, cy + 3, col); c.fill(cx + 4, cy - 3, cx + 5, cy + 3, col); tri(c, cx + 1, cy - 2, 3, 5, true, col); }
  /** Not 1/8 (10x14 px) dengan kepala, tangkai, dan bendera. */
  public static void note(DrawContext c, int x, int y, int col) { rrect(c, x, y + 9, 6, 5, 2, col); c.fill(x + 5, y + 1, x + 6, y + 11, col); c.fill(x + 6, y + 1, x + 10, y + 3, col); c.fill(x + 8, y + 3, x + 10, y + 7, col); }
  public static void magnifier(DrawContext c, int x, int y, int col) { for (int a = 0; a < 360; a += 30) { int px = x + 3 + (int) Math.round(3 * Math.cos(Math.toRadians(a))), py = y + 3 + (int) Math.round(3 * Math.sin(Math.toRadians(a))); c.fill(px, py, px + 1, py + 1, col); } for (int i = 0; i < 3; i++) c.fill(x + 6 + i, y + 6 + i, x + 8 + i, y + 8 + i, col); }
  public static void eq(DrawContext c, int x, int y, boolean on, int col) { long t = System.currentTimeMillis(); for (int i = 0; i < 4; i++) { int hh = on ? 3 + (int) ((Math.sin(t / 160.0 + i * 1.7) + 1) * 4.5) : 3; c.fill(x + i * 3, y + 12 - hh, x + i * 3 + 2, y + 12, col); } }
  public static void heart(DrawContext c, int x, int y, int col) { String[] r = {".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."}; for (int i = 0; i < 6; i++) for (int j = 0; j < 7; j++) if (r[i].charAt(j) == 'X') c.fill(x + j, y + i, x + j + 1, y + i + 1, col); }
  public static void clock(DrawContext c, int cx, int cy, int col) { for (int a = 0; a < 360; a += 30) { int px = cx + (int) Math.round(5 * Math.cos(Math.toRadians(a))), py = cy + (int) Math.round(5 * Math.sin(Math.toRadians(a))); c.fill(px, py, px + 1, py + 1, col); } c.fill(cx, cy - 3, cx + 1, cy + 1, col); c.fill(cx, cy, cx + 3, cy + 1, col); }
  public static void folder(DrawContext c, int x, int y, int col) { c.fill(x, y + 1, x + 4, y + 3, col); rrect(c, x, y + 2, 10, 7, 1, col); }
  public static void bars(DrawContext c, int x, int y, int col) { c.fill(x, y + 4, x + 3, y + 10, col); c.fill(x + 4, y, x + 7, y + 10, col); c.fill(x + 8, y + 3, x + 11, y + 10, col); }
  public static void gear(DrawContext c, int cx, int cy, int col) { for (int a = 0; a < 360; a += 45) { int px = cx + (int) Math.round(5 * Math.cos(Math.toRadians(a))), py = cy + (int) Math.round(5 * Math.sin(Math.toRadians(a))); c.fill(px - 1, py - 1, px + 1, py + 1, col); } for (int a = 0; a < 360; a += 40) { int px = cx + (int) Math.round(3 * Math.cos(Math.toRadians(a))), py = cy + (int) Math.round(3 * Math.sin(Math.toRadians(a))); c.fill(px, py, px + 1, py + 1, col); } }
  public static void cross(DrawContext c, int cx, int cy, int col) { for (int i = -3; i <= 3; i++) { c.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, col); c.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, col); } }
  /** Cover lagu: gambar album dari tag ID3 (pixel art 32x32) atau gradien + logo nada bila tidak ada gambar. */
  public static void cover(DrawContext c, int x, int y, int sz, int r, Track t, int ca) {
    r = Math.min(r, sz / 2);
    if (t != null) { boolean big = sz >= 40; net.minecraft.util.Identifier id = t.hd(big); if (id != null) { int S = big ? Meta.BIG : Meta.SMALL; c.getMatrices().pushMatrix(); c.getMatrices().translate(x, y); float k = sz / (float) S; c.getMatrices().scale(k, k); TexBackend.draw(c, id, 0, 0, 0, 0, S, S, S, S, argb(ca, 0xFFFFFF)); c.getMatrices().popMatrix(); return; } }
    if (t != null && t.art != null) {
      int n = Math.max(2, sz / 2);
      for (int cy = 0; cy < n; cy++) { int py = cy * 2, ins = inset(Math.min(sz - 1, py + 1), sz, r); for (int cx = 0; cx < n; cx++) { int px = cx * 2; if (px + 2 <= ins || px >= sz - ins) continue; c.fill(x + px, y + py, x + px + 2, y + py + 2, t.art[(cy * 32 / n) * 32 + (cx * 32 / n)]); } }
    } else {
      rrectGradient(c, x, y, sz, sz, r, t != null ? t.c1 : 0xC7CCD4, t != null ? t.c2 : 0x6F7A8C);
      if (sz >= 16) note(c, x + (sz - 10) / 2, y + (sz - 14) / 2, argb((int) (215 * ca / 255f), 0xFFFFFF));
    }
    if (ca < 250) rrect(c, x, y, sz, sz, r, argb(255 - ca, 0x3A404A));
  }
  public static void lines(DrawContext c, int x, int y, int col) { c.fill(x, y + 1, x + 10, y + 3, col); c.fill(x, y + 5, x + 7, y + 7, col); c.fill(x, y + 9, x + 10, y + 11, col); }
  public static void palette(DrawContext c, int x, int y, int col) { rrect(c, x, y, 11, 11, 5, col); int d = argb(170, 0x3A404A); c.fill(x + 2, y + 4, x + 4, y + 6, d); c.fill(x + 5, y + 2, x + 7, y + 4, d); c.fill(x + 7, y + 5, x + 9, y + 7, d); }
}
