package com.minefy;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import java.util.List;
/** GUI utama 7Sins Music: Dynamic Island + navigation pill + halaman MENU / MUSIC / SEARCH / SPEC / SETTINGS. */
public class MinefyScreen extends Screen {
  public enum Page { NONE, MENU, MUSIC, SEARCH, LYRICS, STYLE, SPEC, SETTINGS }
  public static Page last = Page.MUSIC;
  private Page page, shown; private final MusicPlayer p = MusicPlayer.I; private TextFieldWidget search; private boolean closing, focusReq; private int scrollT, navY, curOx, curOy; private float curS = 1;
  private static final String[] TABS = {"Playlist", "Library", "Recent", "Favorites"}, SIDE = {"Search", "Recently Played", "Favorites", "Playlists", "Local Files"}, SRC = {"All", "Spotify", "YouTube Music", "Local"},
    TGN = {"Enable Music Player", "Enable Dynamic Island", "Enable Audio Visualizer", "Enable Floating 3D Lyrics", "Enable Lyrics Animation", "Auto Sync Lyrics", "Follow Spotify"}, LSRC = {"Auto", "LRCLIB", "NetEase"}, SLN = {"Blur Intensity", "UI Scale", "Animation Speed", "Music Volume"};
  private static final int[] TABMODE = {3, 0, 1, 2}, SIDEMODE = {0, 1, 2, 3, 0}, SMIN = {0, 70, 50, 0}, SMAX = {100, 130, 200, 100}, SSTEP = {5, 5, 10, 5}, CHIPX = {128, 174, 246, 344}, CHIPW = {40, 66, 92, 54};
  private static int[] dim(Page g) { return switch (g) { case MENU -> new int[]{420, 118}; case SEARCH -> new int[]{640, 232}; case SPEC -> new int[]{580, 150}; case SETTINGS -> new int[]{580, 210}; case LYRICS -> new int[]{580, 222}; default -> new int[]{580, 170}; }; }
  public MinefyScreen(Page start) {
    super(Text.literal("7Sins Music")); page = start; shown = start != Page.NONE ? start : (last == Page.NONE ? Page.MUSIC : last); int[] d = dim(shown);
    Anim.set("scr.open", 0); Anim.set("pg", 0); Anim.set("pw", d[0]); Anim.set("ph", d[1]); Anim.set("po", page == Page.NONE ? 0 : 1); Anim.set("nav.x", navIdx() * 62); Anim.set("scroll", 0); focusReq = start == Page.SEARCH;
  }
  private int navIdx() { return switch (page) { case MENU -> 0; case LYRICS -> 2; case STYLE -> 3; case SPEC -> 4; case SETTINGS -> 5; default -> 1; }; }
  private void go(Page np) { if (np == page) return; page = np; if (np != Page.NONE) shown = np; Anim.set("pg", 0); Anim.set("scroll", 0); scrollT = 0; if (np == Page.SEARCH) focusReq = true; }
  @Override public boolean shouldPause() { return false; }
  @Override public void renderBackground(DrawContext c, int mx, int my, float d) {}
  @Override public void close() { if (page == Page.SEARCH) { go(Page.MUSIC); return; } closing = true; }
  @Override protected void init() {
    search = new TextFieldWidget(textRenderer, 0, 0, 300, 18, Text.literal("Search")); search.setDrawsBackground(false); search.setPlaceholder(Text.literal("Search songs, artists, albums, playlists...")); search.setEditableColor(0xFFFFFFFF);
    search.setText(p.query); search.setChangedListener(q -> { p.query = q; scrollT = 0; Anim.set("scroll", 0); }); search.visible = false; addDrawableChild(search);
  }
  // ---------- helpers ----------
  private void txt(DrawContext c, String t, int x, int y, int rgb, int a) { if (a > 4 && !t.isEmpty()) c.drawText(textRenderer, t, x, y, Glass.argb(a, rgb), true); }
  private void ctr(DrawContext c, String t, int cx, int y, int rgb, int a) { txt(c, t, cx - textRenderer.getWidth(t) / 2, y, rgb, a); }
  private String trim(String s, int w) { return textRenderer.trimToWidth(s, w); }
  private static boolean in(double x, double y, int bx, int by, int w, int h) { return x >= bx && x < bx + w && y >= by && y < by + h; }
  private static String fmt(double s) { int t = (int) s; return t / 60 + ":" + String.format("%02d", t % 60); }
  private float hv(String k, boolean hot) { return Anim.to(k, hot ? 1 : 0, 18); }
  private void art(DrawContext c, int x, int y, int sz, int r, Track t, int ca) { Glass.cover(c, x, y, sz, r, t, ca); }
  private boolean tget(int id) { Config g = p.cfg; return switch (id) { case 0 -> g.player; case 1 -> g.topBar; case 2 -> g.visualizer; case 3 -> g.lyrics3d; case 4 -> g.lyricsAnim; case 6 -> g.followSpotify; case 7 -> g.lyricBold; default -> g.autoSync; }; }
  private void tflip(int id) { Config g = p.cfg; switch (id) { case 0 -> g.player = !g.player; case 1 -> g.topBar = !g.topBar; case 2 -> g.visualizer = !g.visualizer; case 3 -> g.lyrics3d = !g.lyrics3d; case 4 -> g.lyricsAnim = !g.lyricsAnim; case 6 -> g.followSpotify = !g.followSpotify; case 7 -> g.lyricBold = !g.lyricBold; default -> g.autoSync = !g.autoSync; } g.save(); }
  private int sget(int i) { Config g = p.cfg; return switch (i) { case 0 -> g.blur; case 1 -> g.uiScale; case 2 -> g.animSpeed; default -> g.volume; }; }
  private void sset(int i, int v) { Config g = p.cfg; v = Math.max(SMIN[i], Math.min(SMAX[i], v)); switch (i) { case 0 -> g.blur = v; case 1 -> g.uiScale = v; case 2 -> g.animSpeed = v; default -> g.volume = v; } g.save(); }
  private void tog(DrawContext c, int x, int y, int id, int ca) { float tg = Anim.to("tg." + id, tget(id) ? 1 : 0, 16); Glass.rrect(c, x, y, 26, 13, 6, Glass.argb((int) ((55 + 100 * tg) * ca / 255f), 0xFFFFFF)); Glass.rrect(c, x + 1 + Math.round(13 * tg), y + 1, 11, 11, 5, Glass.argb(ca, 0xFFFFFF)); }
  private void ctl(DrawContext c, String key, int cx, int cy, double lx, double ly, int r, boolean on, int a) { float h = hv("c." + key, Math.hypot(lx - cx, ly - cy) <= r); float base = r == 13 ? .30f : (on ? .26f : 0f); int al = (int) ((base + .16f * h) * a); if (al > 1) Glass.rrect(c, cx - r, cy - r, r * 2, r * 2, r, Glass.argb(al, 0xFFFFFF)); }
  private float rowOff(int r) { return r - Anim.get("scroll"); }
  // ---------- render ----------
  @Override public void render(DrawContext c, int mx, int my, float delta) {
    Anim.frame(); Anim.speed = p.cfg.animSpeed / 100f; Glass.frost = p.cfg.blur / 100f; if (shown == Page.SPEC) HardwareMonitor.I.request();
    float k = Anim.to("scr.open", closing ? 0 : 1, 12); if (closing && k <= 0f) { Island.expanded = false; if (shown != Page.NONE) last = shown; client.setScreen(null); return; }
    float po = Anim.to("po", page == Page.NONE ? 0 : 1, 12), pg = Anim.to("pg", 1, 14); int[] d = dim(shown); float aw = Anim.to("pw", d[0], 12), ah = Anim.to("ph", d[1], 12);
    Island.render(c, mx, my, true); navY = Math.round(Island.Y + Island.occupied()); float pk = k * po; if (pk > .02f) nav(c, mx, my, pk);
    int oy = navY + 22 + 6; float s = Math.min(p.cfg.uiScale / 100f, Math.min((width - 10f) / aw, (height - oy - 6f) / ah)); int ox = Math.round((width - aw * s) / 2f); curOx = ox; curOy = oy; curS = s;
    if (pk > .02f) {
      c.getMatrices().pushMatrix(); c.getMatrices().translate(ox + aw * s / 2f, oy + (1 - pk) * -10); float pop = .94f + .06f * pk; c.getMatrices().scale(s * pop, s * pop); c.getMatrices().translate(-aw / 2f, 0);
      Glass.glass(c, 0, 0, Math.round(aw), Math.round(ah), 20, pk); double lx = (mx - ox) / s, ly = (my - oy) / s; int ca = (int) (255 * pk * pg);
      if (ca > 4) { if (shown == Page.MENU) menuR(c, lx, ly, ca); else if (shown == Page.MUSIC) musicR(c, lx, ly, ca); else if (shown == Page.SEARCH) searchR(c, lx, ly, ca); else if (shown == Page.LYRICS) lyricsR(c, lx, ly, ca); else if (shown == Page.STYLE) styleR(c, lx, ly, ca); else if (shown == Page.SPEC) specR(c, ca); else if (shown == Page.SETTINGS) settingsR(c, lx, ly, ca); }
      c.getMatrices().popMatrix();
    }
    boolean sv = shown == Page.SEARCH && page == Page.SEARCH && pk >= .98f && pg >= .98f && Math.abs(aw - 640) < .6f && Math.abs(ah - 232) < .6f;
    search.visible = sv; search.setX(Math.round(ox + 154 * s)); search.setY(Math.round(oy + 14 * s)); search.setWidth(Math.round(430 * s));
    if (sv && focusReq) { focusReq = false; setFocused(search); search.setFocused(true); } if (!sv && search.isFocused()) search.setFocused(false);
    super.render(c, mx, my, delta);
  }
  private void nav(DrawContext c, int mx, int my, float a) {
    int n = 6, iw = 62, w = n * iw + 16, x = (width - w) / 2, y = navY, ta = (int) (255 * a), idx = navIdx(); Glass.glass(c, x, y, w, 22, 11, a); float nx = Anim.to("nav.x", idx * iw, 16); Glass.rrect(c, x + 9 + Math.round(nx), y + 3, iw - 2, 16, 8, Glass.argb((int) (80 * a), 0xFFFFFF));
    String[] L = {"MENU", "Music", "Lyrics", "Style", "Spec", "Settings"};
    for (int i = 0; i < n; i++) {
      int ix = x + 8 + i * iw; float h = hv("nv." + i, in(mx, my, ix, y, iw, 22)); if (i != idx && h > .02f) Glass.rrect(c, ix + 1, y + 3, iw - 2, 16, 8, Glass.argb((int) (30 * h * a), 0xFFFFFF));
      int col = Glass.argb(ta, 0xFFFFFF), tw = textRenderer.getWidth(L[i]), ic = i == 0 ? 0 : 14, sx = ix + iw / 2 - (tw + ic) / 2;
      if (i == 1) Glass.note(c, sx, y + 4, col); else if (i == 2) Glass.lines(c, sx, y + 5, col); else if (i == 3) Glass.palette(c, sx, y + 5, col); else if (i == 4) Glass.bars(c, sx, y + 6, col); else if (i == 5) Glass.gear(c, sx + 5, y + 11, col);
      txt(c, L[i], sx + ic, y + 7, idx == i ? 0xFFFFFF : 0xD0D3D9, ta);
    }
  }
  private void menuR(DrawContext c, double lx, double ly, int ca) {
    String[] nm = {"Music", "Search", "Spec", "Settings"};
    for (int i = 0; i < 4; i++) { int x = 14 + i * 100, y = 14; float h = hv("m." + i, in(lx, ly, x, y, 92, 56)); Glass.rrect(c, x, y, 92, 56, 12, Glass.argb((int) ((34 + 40 * h) * ca / 255f), 0xFFFFFF)); int cx = x + 46, cy = y + 22, col = Glass.argb(ca, 0xFFFFFF);
      if (i == 0) Glass.note(c, cx - 5, cy - 7, col); else if (i == 1) Glass.magnifier(c, cx - 4, cy - 4, col); else if (i == 2) Glass.bars(c, cx - 5, cy - 5, col); else Glass.gear(c, cx, cy, col); ctr(c, nm[i], cx, y + 40, 0xFFFFFF, ca); }
    Track t = p.track(); txt(c, t != null && p.loaded ? trim("Now playing: " + t.title + " - " + t.artist, 390) : "Nothing playing", 14, 84, 0xFFFFFF, ca); txt(c, "M: menu    N: Dynamic Island cursor    Esc: close", 14, 98, 0xB8BCC2, ca);
  }
  private void musicR(DrawContext c, double lx, double ly, int ca) {
    Track t = p.track(); boolean on = p.cfg.player; int cb = on ? ca : (int) (ca * .4f), dv = Glass.argb((int) (50 * ca / 255f), 0xFFFFFF); c.fill(166, 14, 167, 156, dv); c.fill(424, 14, 425, 156, dv);
    float pl = Anim.to("cover", p.playing ? 1 : 0, 7); int in = Math.round((1 - pl) * 3), cs = 56 - in * 2; art(c, 14 + in, 14 + in, cs, 9, t, ca);
    txt(c, t != null ? trim(t.title, 80) : "No track", 78, 20, 0xFFFFFF, cb); txt(c, t != null ? trim(t.artist, 80) : "", 78, 34, 0xD6D9DE, cb);
    double pos = t != null ? Math.min(p.position(), t.duration) : 0, dur = t != null ? t.duration : 0; float fr = dur > 0 ? (float) (pos / dur) : 0; if (Math.abs(fr - Anim.get("prog")) > .25f) Anim.set("prog", fr); float pf = Anim.to("prog", fr, 22);
    float ph = hv("prog.h", in(lx, ly, 10, 78, 148, 14) && on); int bh = 3 + Math.round(ph * 2), by = 85 - bh / 2;
    Glass.rrect(c, 14, by, 140, bh, 2, Glass.argb((int) (70 * ca / 255f), 0xFFFFFF)); Glass.rrect(c, 14, by, Math.max(bh, (int) (140 * pf)), bh, 2, Glass.argb(cb, 0xFFFFFF));
    txt(c, fmt(pos), 14, 94, 0xD6D9DE, cb); String ds = fmt(dur); txt(c, ds, 154 - textRenderer.getWidth(ds), 94, 0xD6D9DE, cb);
    ctl(c, "sh", 26, 124, lx, ly, 10, p.shuffle, cb); ctl(c, "pv", 54, 124, lx, ly, 10, false, cb); ctl(c, "pp", 84, 124, lx, ly, 13, true, cb); ctl(c, "nx", 114, 124, lx, ly, 10, false, cb); ctl(c, "rp", 142, 124, lx, ly, 10, p.repeat, cb);
    int ic = Glass.argb(cb, 0xFFFFFF); Glass.shuffle(c, 26, 124, ic); Glass.prev(c, 54, 124, 8, ic); if (p.playing) Glass.pause(c, 84, 124, 10, ic); else Glass.play(c, 85, 124, 10, ic); Glass.next(c, 114, 124, 8, ic); Glass.repeat(c, 142, 124, ic);
    int vv = p.cfg.volume; txt(c, "Vol", 14, 148, 0xD6D9DE, cb); Glass.rrect(c, 38, 151, 94, 3, 1, Glass.argb((int) (70 * ca / 255f), 0xFFFFFF)); Glass.rrect(c, 38, 151, Math.max(3, 94 * vv / 100), 3, 1, Glass.argb(cb, 0xFFFFFF)); Glass.rrect(c, 35 + 94 * vv / 100, 148, 6, 9, 3, Glass.argb(cb, 0xFFFFFF)); txt(c, vv + "%", 138, 148, 0xD6D9DE, cb);
    float tx = Anim.to("tab.x", 178 + p.tab * 61, 16); Glass.rrect(c, Math.round(tx), 14, 58, 14, 7, Glass.argb((int) (72 * cb / 255f), 0xFFFFFF));
    for (int i = 0; i < 4; i++) { int x = 178 + i * 61; float h = hv("t." + i, in(lx, ly, x, 14, 58, 14) && on); if (p.tab != i && h > .02f) Glass.rrect(c, x, 14, 58, 14, 7, Glass.argb((int) (30 * h * cb / 255f), 0xFFFFFF)); ctr(c, TABS[i], x + 29, 17, p.tab == i ? 0xFFFFFF : 0xD0D3D9, cb); }
    float sh = hv("ms", in(lx, ly, 178, 34, 242, 18) && on); Glass.rrect(c, 178, 34, 242, 18, 9, Glass.argb((int) ((46 + 30 * sh) * cb / 255f), 0x10141B)); Glass.magnifier(c, 186, 39, Glass.argb(cb, 0xFFFFFF)); txt(c, p.query.isEmpty() ? "Search songs, artists, albums..." : trim(p.query, 200), 200, 39, p.query.isEmpty() ? 0xB8BCC2 : 0xFFFFFF, cb);
    List<Integer> vis = p.list(TABMODE[p.tab]); scrollT = MathHelper.clamp(scrollT, 0, Math.max(0, vis.size() - 4)); Anim.to("scroll", scrollT, 14);
    if (vis.isEmpty()) { txt(c, p.tracks.isEmpty() ? "Belum ada lagu." : "Tidak ada lagu di sini.", 186, 74, 0xFFFFFF, cb); if (p.tracks.isEmpty()) { txt(c, "Taruh .mp3 atau .wav di", 186, 88, 0xD0D3D9, cb); txt(c, "config/minefy/music", 186, 100, 0xD0D3D9, cb); } }
    for (int r = 0; r < vis.size(); r++) {
      float yf = 56 + rowOff(r) * 26; float fade = Math.min(MathHelper.clamp((yf - 50) / 6f, 0, 1), MathHelper.clamp((164 - (yf + 24)) / 6f, 0, 1)); if (fade <= .02f) continue;
      int idx = vis.get(r), y = Math.round(yf), ra = (int) (cb * fade); Track q = p.tracks.get(idx); boolean cur = idx == p.cur && p.loaded && !p.spotMode();
      float h = hv("r." + idx, in(lx, ly, 178, y, 242, 24) && ly >= 52 && ly < 164 && on), cv = Anim.to("rc." + idx, cur ? 1 : 0, 14); int bga = (int) ((64 * cv + 32 * h * (1 - cv)) * ra / 255f); if (bga > 1) Glass.rrect(c, 178, y, 242, 24, 9, Glass.argb(bga, 0xFFFFFF));
      art(c, 183, y + 3, 18, 5, q, ra); txt(c, trim(q.title, 150), 207, y + 3, 0xFFFFFF, ra); txt(c, trim(q.artist, 150), 207, y + 13, 0xCDD0D6, ra);
      if (cur) Glass.eq(c, 396, y + 6, p.playing, Glass.argb(ra, 0xFFFFFF)); else { String d = fmt(q.duration); txt(c, d, 412 - textRenderer.getWidth(d), y + 8, 0xCDD0D6, ra); }
    }
    txt(c, "Music settings", 438, 16, 0xFFFFFF, ca); int[] ids = {0, 3, 4, 5}; String[] nm = {"Music Player", "Floating 3D Lyrics", "Lyrics Animation", "Auto Sync Lyrics"};
    for (int i = 0; i < 4; i++) { int y = 36 + i * 26; float h = hv("s." + i, in(lx, ly, 432, y - 4, 140, 22)); if (h > .02f) Glass.rrect(c, 432, y - 4, 140, 22, 9, Glass.argb((int) (26 * h * ca / 255f), 0xFFFFFF)); txt(c, nm[i], 438, y + 2, 0xFFFFFF, ca); tog(c, 542, y, ids[i], ca); }
  }
  private void emptyMsg(DrawContext c, int ca) {
    if (p.source == 1) { txt(c, "Spotify belum terhubung.", 140, 110, 0xFFFFFF, ca); txt(c, "Login OAuth dan pencarian Spotify menyusul di tahap berikutnya.", 140, 124, 0xD0D3D9, ca); }
    else if (p.source == 2) { txt(c, "YouTube Music belum terhubung.", 140, 110, 0xFFFFFF, ca); txt(c, "Pencarian metadata YouTube menyusul di tahap berikutnya.", 140, 124, 0xD0D3D9, ca); }
    else if (p.tracks.isEmpty()) { txt(c, p.scanning ? "Memindai folder musik..." : "Belum ada lagu lokal.", 140, 110, 0xFFFFFF, ca); txt(c, "Taruh .mp3 atau .wav di config/minefy/music, lalu klik Rescan di Local Files.", 140, 124, 0xD0D3D9, ca); }
    else txt(c, "Tidak ada hasil.", 140, 110, 0xFFFFFF, ca);
  }
  private void searchR(DrawContext c, double lx, double ly, int ca) {
    c.fill(118, 14, 119, 218, Glass.argb((int) (50 * ca / 255f), 0xFFFFFF)); float sy = Anim.to("side.y", 14 + p.view * 30, 16); Glass.rrect(c, 12, Math.round(sy), 100, 26, 10, Glass.argb((int) (72 * ca / 255f), 0xFFFFFF));
    for (int i = 0; i < 5; i++) { int y = 14 + i * 30; float h = hv("sd." + i, in(lx, ly, 12, y, 100, 26)); if (p.view != i && h > .02f) Glass.rrect(c, 12, y, 100, 26, 10, Glass.argb((int) (28 * h * ca / 255f), 0xFFFFFF)); int col = Glass.argb(ca, 0xFFFFFF);
      if (i == 0) Glass.magnifier(c, 20, y + 9, col); else if (i == 1) Glass.clock(c, 26, y + 13, col); else if (i == 2) Glass.heart(c, 22, y + 10, col); else if (i == 3) Glass.note(c, 22, y + 6, col); else Glass.folder(c, 21, y + 9, col); txt(c, SIDE[i], 40, y + 9, p.view == i ? 0xFFFFFF : 0xD6D9DE, ca); }
    Glass.rrect(c, 128, 12, 500, 22, 11, Glass.argb((int) (60 * ca / 255f), 0x10141B)); Glass.magnifier(c, 136, 18, Glass.argb(ca, 0xFFFFFF)); float xh = hv("sx", Math.hypot(lx - 612, ly - 23) <= 9); if (xh > .02f) Glass.rrect(c, 603, 14, 18, 18, 9, Glass.argb((int) (50 * xh * ca / 255f), 0xFFFFFF)); Glass.cross(c, 612, 23, Glass.argb(ca, 0xFFFFFF));
    for (int i = 0; i < 4; i++) { float h = hv("ch." + i, in(lx, ly, CHIPX[i], 42, CHIPW[i], 16)), sel = Anim.to("chs." + i, p.source == i ? 1 : 0, 16); Glass.rrect(c, CHIPX[i], 42, CHIPW[i], 16, 8, Glass.argb((int) ((36 + 70 * sel + 30 * h) * ca / 255f), 0xFFFFFF)); ctr(c, SRC[i], CHIPX[i] + CHIPW[i] / 2, 46, 0xFFFFFF, ca); }
    String[] hd = {p.query.isEmpty() ? "Local library" : "Results", "Recently Played", "Favorites", "Playlists (subfolder di folder musik)", "Local Files - config/minefy/music"}; txt(c, hd[p.view], 130, 66, 0xFFFFFF, ca);
    if (p.view == 4) { float rh = hv("rs", in(lx, ly, 556, 62, 72, 14)); Glass.rrect(c, 556, 62, 72, 14, 7, Glass.argb((int) ((40 + 50 * rh) * ca / 255f), 0xFFFFFF)); ctr(c, p.scanning ? "Scanning..." : "Rescan", 592, 65, 0xFFFFFF, ca); }
    List<Integer> vis = p.source == 1 || p.source == 2 ? List.of() : p.list(SIDEMODE[p.view]); scrollT = MathHelper.clamp(scrollT, 0, Math.max(0, vis.size() - 5)); Anim.to("scroll", scrollT, 14); if (vis.isEmpty()) emptyMsg(c, ca);
    for (int r = 0; r < vis.size(); r++) {
      float yf = 80 + rowOff(r) * 28; float fade = Math.min(MathHelper.clamp((yf - 74) / 6f, 0, 1), MathHelper.clamp((226 - (yf + 26)) / 6f, 0, 1)); if (fade <= .02f) continue;
      int idx = vis.get(r), y = Math.round(yf), ra = (int) (ca * fade); Track q = p.tracks.get(idx); boolean cur = idx == p.cur && p.loaded && !p.spotMode();
      float h = hv("r." + idx, in(lx, ly, 128, y, 500, 26) && ly >= 76 && ly < 226), cv = Anim.to("rc." + idx, cur ? 1 : 0, 14); int bga = (int) ((64 * cv + 32 * h * (1 - cv)) * ra / 255f); if (bga > 1) Glass.rrect(c, 128, y, 500, 26, 10, Glass.argb(bga, 0xFFFFFF));
      art(c, 134, y + 3, 20, 5, q, ra); txt(c, trim(q.title, 220), 162, y + 4, 0xFFFFFF, ra); txt(c, trim(q.artist + (q.playlist.isEmpty() ? "" : "  |  " + q.playlist), 220), 162, y + 14, 0xCDD0D6, ra);
      Glass.rrect(c, 400, y + 5, 54, 16, 8, Glass.argb((int) (36 * ra / 255f), 0xFFFFFF)); Glass.folder(c, 406, y + 9, Glass.argb(ra, 0xFFFFFF)); txt(c, "Local", 420, y + 9, 0xFFFFFF, ra);
      String d = fmt(q.duration); txt(c, d, 520 - textRenderer.getWidth(d), y + 9, 0xCDD0D6, ra); Glass.heart(c, 538, y + 10, Glass.argb(p.isFav(q) ? ra : (int) (ra * .35f), 0xFFFFFF));
      boolean ph = Math.hypot(lx - 596, ly - (y + 13)) <= 9; float pb = hv("pb." + idx, ph); Glass.rrect(c, 587, y + 4, 18, 18, 9, Glass.argb((int) ((46 + 60 * pb) * ra / 255f), 0xFFFFFF)); if (cur && p.playing) Glass.pause(c, 596, y + 13, 8, Glass.argb(ra, 0xFFFFFF)); else Glass.play(c, 597, y + 13, 8, Glass.argb(ra, 0xFFFFFF));
    }
  }
  private String pct(double v) { return v < 0 ? "N/A" : String.format("%.0f%%", v); }
  private String deg(double v) { return v < 0 ? "N/A" : String.format("%.0f C", v); }
  private String gb(double b) { return b < 0 ? "N/A" : String.format("%.1f GB", b / 1073741824.0); }
  private void bar(DrawContext c, int x, int y, int w, double frac, int ca) { Glass.rrect(c, x, y, w, 4, 2, Glass.argb((int) (60 * ca / 255f), 0xFFFFFF)); if (frac >= 0) Glass.rrect(c, x, y, Math.max(4, (int) (w * Math.min(1, frac))), 4, 2, Glass.argb(ca, 0xFFFFFF)); }
  private void kv(DrawContext c, int x, int y, int w, String k, String v, int ca) { txt(c, k, x, y, 0xCDD0D6, ca); txt(c, v, x + w - textRenderer.getWidth(v), y, 0xFFFFFF, ca); }
  private void specR(DrawContext c, int ca) {
    HardwareMonitor h = HardwareMonitor.I; String[] ti = {"CPU", "GPU", "RAM"};
    for (int i = 0; i < 3; i++) { int x = 12 + i * 190; Glass.rrect(c, x, 12, 176, 126, 14, Glass.argb((int) (30 * ca / 255f), 0xFFFFFF)); txt(c, ti[i], x + 12, 20, 0xFFFFFF, ca); }
    txt(c, trim(h.cpuName, 152), 24, 34, 0xCDD0D6, ca); kv(c, 24, 54, 152, "Usage", pct(h.cpuUse), ca); bar(c, 24, 66, 152, h.cpuUse < 0 ? -1 : h.cpuUse / 100, ca); kv(c, 24, 80, 152, "Temperature", deg(h.cpuTemp), ca);
    txt(c, trim(h.gpuName, 152), 214, 34, 0xCDD0D6, ca); kv(c, 214, 54, 152, "Usage", pct(h.gpuUse), ca); bar(c, 214, 66, 152, h.gpuUse < 0 ? -1 : h.gpuUse / 100, ca); kv(c, 214, 80, 152, "Temperature", deg(h.gpuTemp), ca);
    kv(c, 214, 96, 152, "VRAM", h.vramUsed < 0 ? "N/A" : String.format("%.0f / %.0f MB", h.vramUsed, h.vramTotal), ca); bar(c, 214, 108, 152, h.vramUsed < 0 ? -1 : h.vramUsed / h.vramTotal, ca);
    double avail = h.ramTotal < 0 ? -1 : h.ramTotal - h.ramUsed, use = h.ramTotal <= 0 ? -1 : h.ramUsed / h.ramTotal * 100; txt(c, "System memory", 404, 34, 0xCDD0D6, ca); kv(c, 404, 54, 152, "Total", gb(h.ramTotal), ca); kv(c, 404, 68, 152, "Used", gb(h.ramUsed), ca); kv(c, 404, 82, 152, "Available", gb(avail), ca); kv(c, 404, 96, 152, "Usage", pct(use), ca); bar(c, 404, 108, 152, use < 0 ? -1 : use / 100, ca);
    if (h.cpuUse < 0 && h.ramTotal < 0) txt(c, "Membaca data...", 12, 142, 0xB8BCC2, ca);
  }
  private void settingsR(DrawContext c, double lx, double ly, int ca) {
    c.fill(284, 14, 285, 156, Glass.argb((int) (50 * ca / 255f), 0xFFFFFF));
    for (int i = 0; i < 7; i++) { int y = 16 + i * 24; float h = hv("st." + i, in(lx, ly, 10, y - 4, 266, 22)); if (h > .02f) Glass.rrect(c, 10, y - 4, 266, 22, 9, Glass.argb((int) (26 * h * ca / 255f), 0xFFFFFF)); txt(c, TGN[i], 16, y + 2, 0xFFFFFF, ca); tog(c, 242, y, i, ca); }
    for (int i = 0; i < 4; i++) { int y = 14 + i * 26, v = sget(i); txt(c, SLN[i], 300, y + 4, 0xFFFFFF, ca); float f = (v - SMIN[i]) / (float) (SMAX[i] - SMIN[i]); float h = hv("sl." + i, in(lx, ly, 416, y, 112, 16));
      Glass.rrect(c, 420, y + 6, 100, 4, 2, Glass.argb((int) (60 * ca / 255f), 0xFFFFFF)); Glass.rrect(c, 420, y + 6, Math.max(4, (int) (100 * f)), 4, 2, Glass.argb(ca, 0xFFFFFF)); int kx = 420 + (int) (100 * f); Glass.rrect(c, kx - 4, y + 4 - Math.round(h), 8 + Math.round(h * 2), 8 + Math.round(h * 2), 5, Glass.argb(ca, 0xFFFFFF)); txt(c, v + "%", 534, y + 4, 0xD6D9DE, ca); }
    int y = 14 + 4 * 26; txt(c, "Default Music Source", 300, y + 4, 0xFFFFFF, ca); float h = hv("dsrc", in(lx, ly, 420, y, 104, 16)); Glass.rrect(c, 420, y, 104, 16, 8, Glass.argb((int) ((40 + 50 * h) * ca / 255f), 0xFFFFFF)); ctr(c, SRC[Math.max(0, Math.min(3, p.cfg.source))], 472, y + 4, 0xFFFFFF, ca);
    int yb = 146; SpotifyBridge sb = p.sp; boolean ok = p.cfg.followSpotify && sb.session; txt(c, "Spotify Status", 300, yb + 2, 0xFFFFFF, ca); Glass.rrect(c, 392, yb + 3, 6, 6, 3, Glass.argb((int) ((ok ? 255 : 90) * ca / 255f), 0xFFFFFF));
    txt(c, trim(!p.cfg.followSpotify ? "Follow Spotify: OFF" : (ok ? "Connected" : "Not connected - " + sb.status), 160), 402, yb + 2, ok ? 0xFFFFFF : 0xCDD0D6, ca);
    Track tk = p.track(); txt(c, trim(ok ? "Now: " + sb.title + " - " + sb.artist : "Buka aplikasi Spotify (Windows) lalu putar lagu", 262), 300, yb + 14, 0xCDD0D6, ca);
    String lst = tk == null ? "Lyrics: -" : (tk.lyrics.isEmpty() ? (tk.status.equals("searching") ? "Lyrics: mencari..." : "Lyrics: belum ada") : "Lyrics: " + tk.lyrics.size() + " baris" + (tk.hasWords() ? " (word by word)" : "")); txt(c, lst, 300, yb + 26, 0xCDD0D6, ca);
    float rb = hv("rcb", in(lx, ly, 300, 186, 118, 16)), fb = hv("flb", in(lx, ly, 424, 186, 76, 16)), sc = hv("lsc", in(lx, ly, 506, 186, 62, 16));
    Glass.rrect(c, 300, 186, 118, 16, 8, Glass.argb((int) ((40 + 50 * rb) * ca / 255f), 0xFFFFFF)); ctr(c, "Reconnect Spotify", 359, 190, 0xFFFFFF, ca); Glass.rrect(c, 424, 186, 76, 16, 8, Glass.argb((int) ((40 + 50 * fb) * ca / 255f), 0xFFFFFF)); ctr(c, "Find Lyrics", 462, 190, 0xFFFFFF, ca);
    Glass.rrect(c, 506, 186, 62, 16, 8, Glass.argb((int) ((40 + 50 * sc) * ca / 255f), 0xFFFFFF)); ctr(c, LSRC[Math.floorMod(p.cfg.lyricSource, 3)], 537, 190, 0xFFFFFF, ca);
  }
  private static final int[] LMIN = {50, 50, 20}, LMAX = {200, 150, 100};
  private void chip(DrawContext c, String key, String label, int x, int y, int w, int h, boolean sel, double lx, double ly, int ca) {
    float hh = hv(key + "h", in(lx, ly, x, y, w, h)), sl = Anim.to(key + "s", sel ? 1 : 0, 16); Glass.rrect(c, x, y, w, h, h / 2, Glass.argb((int) ((30 + 70 * sl + 30 * hh) * ca / 255f), 0xFFFFFF)); ctr(c, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF, ca);
  }
  private void slider(DrawContext c, String key, String label, int x, int y, int v, int mn, int mx, double lx, double ly, int ca) {
    float f = (v - mn) / (float) (mx - mn), h = hv(key, in(lx, ly, x + 76, y, 128, 16)); txt(c, label, x, y + 4, 0xFFFFFF, ca); Glass.rrect(c, x + 80, y + 6, 120, 4, 2, Glass.argb((int) (60 * ca / 255f), 0xFFFFFF)); Glass.rrect(c, x + 80, y + 6, Math.max(4, (int) (120 * f)), 4, 2, Glass.argb(ca, 0xFFFFFF));
    int kx = x + 80 + (int) (120 * f); Glass.rrect(c, kx - 4, y + 4 - Math.round(h), 8 + Math.round(h * 2), 8 + Math.round(h * 2), 5, Glass.argb(ca, 0xFFFFFF)); txt(c, v + "%", x + 206, y + 4, 0xD6D9DE, ca);
  }
  private int sliderVal(double lx, int x, int mn, int mx, int step) { double f = MathHelper.clamp((lx - (x + 80)) / 120.0, 0, 1); return (int) Math.round((mn + f * (mx - mn)) / step) * step; }
  private int lyv(int i) { Config g = p.cfg; return i == 0 ? g.lyricSize : i == 1 ? g.lyricDist : g.lyricOpacity; }
  private void lset(int i, int v) { Config g = p.cfg; v = Math.max(LMIN[i], Math.min(LMAX[i], v)); if (i == 0) g.lyricSize = v; else if (i == 1) g.lyricDist = v; else g.lyricOpacity = v; g.save(); }
  private void lyricsR(DrawContext c, double lx, double ly, int ca) {
    Config g = p.cfg; int dv = Glass.argb((int) (50 * ca / 255f), 0xFFFFFF); c.fill(284, 14, 285, 124, dv);
    txt(c, "Lyrics", 14, 20, 0xFFFFFF, ca); tog(c, 242, 18, 3, ca); txt(c, "Lyrics Style", 14, 44, 0xFFFFFF, ca);
    for (int i = 0; i < 2; i++) chip(c, "lm." + i, FloatingLyrics.MODES[i], 14 + i * 104, 56, 100, 16, g.lyricMode == i, lx, ly, ca);
    txt(c, "Animation", 14, 78, 0xFFFFFF, ca);
    for (int i = 0; i < 5; i++) chip(c, "la." + i, FloatingLyrics.ANIMS[i], 14 + (i % 3) * 88, 90 + (i / 3) * 20, 84, 16, g.lyricAnimType == i, lx, ly, ca);
    String[] nm = {"Size", "Distance", "Opacity"}; for (int i = 0; i < 3; i++) slider(c, "lsl." + i, nm[i], 300, 14 + i * 24, lyv(i), LMIN[i], LMAX[i], lx, ly, ca);
    Glass.rrect(c, 300, 88, 266, 38, 12, Glass.argb((int) (46 * ca / 255f), 0x10141B)); FloatingLyrics.preview(c, textRenderer, "The sky sings along with you", g.lyricAnimType, 433, 107, 1.2f * g.lyricSize / 100f, ca);
    c.fill(14, 130, 566, 131, dv); txt(c, "Font  -  " + LyricFont.NAMES[Math.max(0, Math.min(17, g.lyricFont))], 14, 136, 0xFFFFFF, ca);
    for (int i = 0; i < 18; i++) { boolean av = LyricFont.available(i); chip(c, "lf." + i, LyricFont.NAMES[i], 14 + (i % 6) * 93, 148 + (i / 6) * 20, 89, 16, g.lyricFont == i, lx, ly, av ? ca : (int) (ca * .35f)); }
    String eng = TexBackend.AVAILABLE ? "Font engine: ON  (font belum terunduh: " + LyricFont.missing() + ")" : "Font engine: OFF  (build mode aman - hanya font Minecraft)"; txt(c, eng, 14, 208, 0xB8BCC2, ca);
  }
  private void lyricsC(double lx, double ly) {
    Config g = p.cfg; if (in(lx, ly, 10, 14, 266, 22)) { tflip(3); return; }
    for (int i = 0; i < 2; i++) if (in(lx, ly, 14 + i * 104, 56, 100, 16)) { g.lyricMode = i; g.save(); return; }
    for (int i = 0; i < 5; i++) if (in(lx, ly, 14 + (i % 3) * 88, 90 + (i / 3) * 20, 84, 16)) { g.lyricAnimType = i; g.save(); return; }
    for (int i = 0; i < 3; i++) if (in(lx, ly, 376, 14 + i * 24, 128, 16)) { lset(i, sliderVal(lx, 300, LMIN[i], LMAX[i], 10)); return; }
    for (int i = 0; i < 18; i++) if (in(lx, ly, 14 + (i % 6) * 93, 148 + (i / 6) * 20, 89, 16) && LyricFont.available(i)) { g.lyricFont = i; g.save(); return; }
  }
  private void styleR(DrawContext c, double lx, double ly, int ca) {
    Config g = p.cfg; int hov = -1;
    for (int i = 0; i < 22; i++) {
      int x = 14 + (i % 11) * 50, y = 30 + (i / 11) * 24; if (in(lx, ly, x, y, 46, 20)) hov = i; float sel = Anim.to("tc." + i, g.lyricTheme == i ? 1 : 0, 16);
      if (sel > .02f) Glass.rrect(c, x - 2, y - 2, 50, 24, 9, Glass.argb((int) (90 * sel * ca / 255f), 0xFFFFFF));
      for (int cx = 0; cx < 46; cx++) { int ins = Glass.inset(cx, 46, 7); c.fill(x + cx, y + ins, x + cx + 1, y + 20 - ins, 0xFF000000 | FloatingLyrics.color(i, cx / 45f)); }
      if (ca < 250) Glass.rrect(c, x, y, 46, 20, 7, Glass.argb(255 - ca, 0x3A404A));
    }
    txt(c, "Text Color  -  " + FloatingLyrics.THEME_NAMES[hov >= 0 ? hov : g.lyricTheme], 14, 14, 0xFFFFFF, ca);
    txt(c, "Effect", 14, 82, 0xFFFFFF, ca); for (int i = 0; i < 4; i++) chip(c, "fx." + i, FloatingLyrics.FX[i], 14 + i * 64, 94, 60, 16, g.lyricFx == i, lx, ly, ca);
    txt(c, "Font: " + LyricFont.NAMES[Math.max(0, Math.min(17, p.cfg.lyricFont))] + "  (ubah di menu Lyrics)", 300, 82, 0xB8BCC2, ca); txt(c, "Bold text", 300, 98, 0xFFFFFF, ca); tog(c, 380, 96, 7, ca);
    Glass.rrect(c, 14, 118, 552, 42, 14, Glass.argb((int) (46 * ca / 255f), 0x10141B)); FloatingLyrics.preview(c, textRenderer, "The sky sings along with you", g.lyricAnimType, 290, 139, 1.7f * g.lyricSize / 100f, ca);
  }
  private void styleC(double lx, double ly) {
    Config g = p.cfg;
    for (int i = 0; i < 22; i++) if (in(lx, ly, 14 + (i % 11) * 50, 30 + (i / 11) * 24, 46, 20)) { g.lyricTheme = i; g.save(); return; }
    for (int i = 0; i < 4; i++) if (in(lx, ly, 14 + i * 64, 94, 60, 16)) { g.lyricFx = i; g.save(); return; }
    if (in(lx, ly, 296, 92, 150, 22)) tflip(7);
  }
  // ---------- input ----------
  @Override public boolean mouseClicked(Click click, boolean doubled) {
    if (closing) return true; if (super.mouseClicked(click, doubled)) return true; if (click.button() != 0) return false; double mx = click.x(), my = click.y();
    if (Island.click(mx, my, () -> go(Page.MUSIC))) return true;
    if (Anim.get("po") > .5f && my >= navY && my < navY + 22) { int x = (width - (6 * 62 + 16)) / 2; for (int i = 0; i < 6; i++) if (mx >= x + 8 + i * 62 && mx < x + 70 + i * 62) { go(new Page[]{Page.MENU, Page.MUSIC, Page.LYRICS, Page.STYLE, Page.SPEC, Page.SETTINGS}[i]); return true; } }
    if (page == Page.NONE || Anim.get("pg") < .6f) return false; double lx = (mx - curOx) / curS, ly = (my - curOy) / curS;
    if (page == Page.MENU) { Page[] to = {Page.MUSIC, Page.SEARCH, Page.SPEC, Page.SETTINGS}; for (int i = 0; i < 4; i++) if (in(lx, ly, 14 + i * 100, 14, 92, 56)) go(to[i]); }
    else if (page == Page.MUSIC) musicC(lx, ly); else if (page == Page.SEARCH) searchC(lx, ly); else if (page == Page.SETTINGS) settingsC(lx, ly); else if (page == Page.LYRICS) lyricsC(lx, ly); else if (page == Page.STYLE) styleC(lx, ly);
    return true;
  }
  private void musicC(double lx, double ly) {
    int[] ids = {0, 3, 4, 5}; for (int i = 0; i < 4; i++) if (in(lx, ly, 432, 32 + i * 26, 140, 22)) { tflip(ids[i]); return; } if (!p.cfg.player) return;
    if (Math.hypot(lx - 84, ly - 124) <= 13) p.toggle(); else if (Math.hypot(lx - 26, ly - 124) <= 10) p.shuffle = !p.shuffle; else if (Math.hypot(lx - 54, ly - 124) <= 10) p.prev(); else if (Math.hypot(lx - 114, ly - 124) <= 10) p.next(); else if (Math.hypot(lx - 142, ly - 124) <= 10) p.repeat = !p.repeat;
    else if (in(lx, ly, 10, 78, 148, 14) && p.track() != null && p.loaded) p.seek((lx - 14) / 140 * p.track().duration);
    else if (in(lx, ly, 178, 34, 242, 18)) go(Page.SEARCH);
    if (in(lx, ly, 34, 140, 104, 16)) { sset(3, (int) Math.round(MathHelper.clamp((lx - 38) / 94.0, 0, 1) * 100 / 5) * 5); return; }
    for (int i = 0; i < 4; i++) if (in(lx, ly, 178 + i * 61, 14, 58, 14)) { p.tab = i; scrollT = 0; Anim.set("scroll", 0); }
    List<Integer> vis = p.list(TABMODE[p.tab]); if (ly >= 52 && ly < 164) for (int r = 0; r < vis.size(); r++) if (in(lx, ly, 178, Math.round(56 + rowOff(r) * 26), 242, 24)) { p.select(vis.get(r)); break; }
  }
  private void searchC(double lx, double ly) {
    for (int i = 0; i < 5; i++) if (in(lx, ly, 12, 14 + i * 30, 100, 26)) { p.view = i; scrollT = 0; Anim.set("scroll", 0); return; }
    if (Math.hypot(lx - 612, ly - 23) <= 9) { if (!p.query.isEmpty()) search.setText(""); else go(Page.MUSIC); return; }
    for (int i = 0; i < 4; i++) if (in(lx, ly, CHIPX[i], 42, CHIPW[i], 16)) { p.source = i; scrollT = 0; Anim.set("scroll", 0); return; }
    if (p.view == 4 && in(lx, ly, 556, 62, 72, 14)) { p.scan(); return; } if (p.source == 1 || p.source == 2 || !(ly >= 76 && ly < 226)) return;
    List<Integer> vis = p.list(SIDEMODE[p.view]); for (int r = 0; r < vis.size(); r++) { int y = Math.round(80 + rowOff(r) * 28); if (in(lx, ly, 128, y, 500, 26)) { Track q = p.tracks.get(vis.get(r)); if (in(lx, ly, 532, y + 6, 16, 14)) p.toggleFav(q); else p.select(vis.get(r)); return; } }
  }
  private void settingsC(double lx, double ly) {
    for (int i = 0; i < 7; i++) if (in(lx, ly, 10, 12 + i * 24, 266, 22)) { tflip(i); return; }
    for (int i = 0; i < 4; i++) if (in(lx, ly, 416, 14 + i * 26, 112, 16)) { double f = MathHelper.clamp((lx - 420) / 100.0, 0, 1); int v = (int) Math.round((SMIN[i] + f * (SMAX[i] - SMIN[i])) / SSTEP[i]) * SSTEP[i]; sset(i, v); return; }
    if (in(lx, ly, 420, 14 + 4 * 26, 104, 16)) { p.cfg.source = (p.cfg.source + 1) % 4; p.source = p.cfg.source; p.cfg.save(); }
    if (in(lx, ly, 300, 186, 118, 16)) { p.sp.reconnect(); return; } if (in(lx, ly, 424, 186, 76, 16)) { Track t = p.track(); if (t != null) t.refetch(p.cfg.lyricSource); return; } if (in(lx, ly, 506, 186, 62, 16)) { p.cfg.lyricSource = (p.cfg.lyricSource + 1) % 3; p.cfg.save(); }
  }
  @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
    double lx = (mx - curOx) / curS, ly = (my - curOy) / curS;
    if (page == Page.SETTINGS) { for (int i = 0; i < 4; i++) if (in(lx, ly, 416, 14 + i * 26, 112, 16)) { sset(i, sget(i) + (int) Math.signum(v) * SSTEP[i]); return true; } return true; }
    scrollT -= (int) Math.signum(v); return true;
  }
}
