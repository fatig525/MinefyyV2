package com.minefy;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
/** 7Sins Dynamic Island: pill di tengah atas layar (artwork, judul, visualizer, pause, next). Bisa di-expand saat kursor aktif. */
public final class Island {
  public static final int Y = 6, CW = 236, CH = 28, EW = 300, EH = 66;
  public static boolean expanded; private static int gx, gy, gw, gh; private static boolean shown; private static String lastKey = ""; private static long keyAt;
  public static float occupied() { return Anim.get("isl.vis") * (CH + (EH - CH) * Anim.get("isl.e") + 6); }
  private static String fmt(double s) { int t = (int) s; return t / 60 + ":" + String.format("%02d", t % 60); }
  private static void txt(DrawContext c, TextRenderer tr, String s, int x, int y, int rgb, int a) { if (a > 4 && !s.isEmpty()) c.drawText(tr, s, x, y, Glass.argb(a, rgb), true); }
  private static void circ(DrawContext c, String key, int cx, int cy, boolean hot, int a) { float h = Anim.to(key, hot ? 1 : 0, 18); Glass.rrect(c, cx - 9, cy - 9, 18, 18, 9, Glass.argb((int) ((46 + 70 * h) * a / 255f), 0xFFFFFF)); }
  public static void render(DrawContext c, int mx, int my, boolean it) {
    MusicPlayer p = MusicPlayer.I; Config g = p.cfg; Anim.frame(); Anim.speed = g.animSpeed / 100f; Glass.frost = g.blur / 100f;
    boolean show = g.topBar && g.player && (p.loaded || it); shown = show; float vis = Anim.to("isl.vis", show ? 1 : 0, 12);
    float e = Anim.to("isl.e", it && expanded && show ? 1 : 0, 12); if (vis < .01f) return;
    MinecraftClient mc = MinecraftClient.getInstance(); TextRenderer tr = mc.textRenderer; Track t = p.track(); int sw = c.getScaledWindowWidth();
    gw = Math.round(CW + (EW - CW) * e); gh = Math.round(CH + (EH - CH) * e); gx = (sw - gw) / 2; gy = Y; int ta = (int) (255 * vis), cy = gy + 14;
    boolean body = it && mx >= gx && mx < gx + gw && my >= gy && my < gy + gh; float hv = Anim.to("isl.h", body ? 1 : 0, 16);
    String key = t == null ? "" : t.base; if (!key.equals(lastKey)) { lastKey = key; keyAt = System.currentTimeMillis(); } float ak = g.lyricsAnim ? Anim.ease((System.currentTimeMillis() - keyAt) / 420f) : 1f;
    c.getMatrices().pushMatrix(); float sc = 1 + .025f * hv, ccx = gx + gw / 2f, ccy = gy + gh / 2f; c.getMatrices().translate(ccx, ccy + (1 - vis) * -8); c.getMatrices().scale(sc, sc); c.getMatrices().translate(-ccx, -ccy);
    Glass.glass(c, gx, gy, gw, gh, Math.min(14, gh / 2), vis * (1 + .15f * hv));
    int sz = Math.round(16 + 6 * ak), off = (22 - sz) / 2; Glass.rrectGradient(c, gx + 6 + off, gy + 3 + off, sz, sz, 6, t != null ? t.c1 : 0xC7CCD4, t != null ? t.c2 : 0x6F7A8C); if (ta < 250) Glass.rrect(c, gx + 6, gy + 3, 22, 22, 6, Glass.argb(255 - ta, 0x3A404A));
    int pauseCx = gx + gw - 38, nextCx = gx + gw - 16, prevCx = gx + gw - 60, vx = gx + gw - 76 - Math.round(24 * e);
    int tw = vx - (gx + 34) - 6; String title = t != null ? t.title : "Nothing playing", art = t != null ? t.artist : "Press play in the Music page";
    txt(c, tr, tr.trimToWidth(title, tw), gx + 34, gy + 5, 0xFFFFFF, (int) (ta * (.4f + .6f * ak))); txt(c, tr, tr.trimToWidth(art, tw), gx + 34, gy + 15, 0xCDD0D6, ta);
    if (g.visualizer) { float lv = p.playing ? p.audio.level : 0; long now = System.currentTimeMillis(); for (int i = 0; i < 6; i++) { float amp = p.playing ? (.2f + .8f * lv) * (.55f + .45f * (float) Math.sin(now / 130.0 + i * 1.4)) : .12f; int h = 2 + Math.round(amp * 14); c.fill(vx + i * 4, cy - h / 2, vx + i * 4 + 2, cy + (h + 1) / 2, Glass.argb(ta, 0xFFFFFF)); } }
    int ic = Glass.argb(ta, 0xFFFFFF);
    if (e > .02f) { circ(c, "isl.b0", prevCx, cy, it && Math.hypot(mx - prevCx, my - cy) <= 9, (int) (ta * e)); Glass.prev(c, prevCx, cy, 6, Glass.argb((int) (ta * e), 0xFFFFFF)); }
    circ(c, "isl.b1", pauseCx, cy, it && Math.hypot(mx - pauseCx, my - cy) <= 9, ta); if (p.playing) Glass.pause(c, pauseCx, cy, 8, ic); else Glass.play(c, pauseCx + 1, cy, 8, ic);
    circ(c, "isl.b2", nextCx, cy, it && Math.hypot(mx - nextCx, my - cy) <= 9, ta); Glass.next(c, nextCx, cy, 6, ic);
    if (e > .05f && t != null) {
      int ea = (int) (ta * e); double pos = Math.min(p.position(), t.duration); float fr = t.duration > 0 ? (float) (pos / t.duration) : 0; float pf = Anim.to("isl.p", fr, 22);
      Glass.rrect(c, gx + 10, gy + 34, gw - 20, 3, 2, Glass.argb((int) (70 * e * vis), 0xFFFFFF)); Glass.rrect(c, gx + 10, gy + 34, Math.max(3, (int) ((gw - 20) * pf)), 3, 2, Glass.argb(ea, 0xFFFFFF));
      txt(c, tr, fmt(pos), gx + 10, gy + 41, 0xCDD0D6, ea); String d = fmt(t.duration); txt(c, tr, d, gx + gw - 10 - tr.getWidth(d), gy + 41, 0xCDD0D6, ea);
      String ly = t.lineText(t.lineAt(pos, g.autoSync)); if (!ly.isEmpty()) { ly = tr.trimToWidth(ly, gw - 24); txt(c, tr, ly, gx + (gw - tr.getWidth(ly)) / 2, gy + 54, 0xFFFFFF, ea); }
    }
    c.getMatrices().popMatrix();
  }
  public static boolean click(double mx, double my, Runnable openMusic) {
    if (!shown || mx < gx || mx >= gx + gw || my < gy || my >= gy + gh) return false; MusicPlayer p = MusicPlayer.I; Track t = p.track(); float e = Anim.get("isl.e"); int cy = gy + 14;
    if (Math.hypot(mx - (gx + gw - 38), my - cy) <= 9) { p.toggle(); return true; }
    if (Math.hypot(mx - (gx + gw - 16), my - cy) <= 9) { p.next(); return true; }
    if (e > .5f && Math.hypot(mx - (gx + gw - 60), my - cy) <= 9) { p.prev(); return true; }
    if (mx >= gx + 6 && mx < gx + 28 && my >= gy + 3 && my < gy + 25) { openMusic.run(); return true; }
    if (e > .5f && t != null && p.loaded && my >= gy + 30 && my < gy + 41 && mx >= gx + 10 && mx < gx + gw - 10) { p.seek((mx - gx - 10) / (gw - 20) * t.duration); return true; }
    expanded = !expanded; return true;
  }
}
