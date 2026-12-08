package com.minefy;
import net.minecraft.util.Identifier;
import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/**
 * Font lirik dari file TTF (Google Fonts, lisensi OFL) yang dirender dengan Java AWT jadi gambar gradien + efek,
 * lalu diunggah sebagai tekstur. Render di thread terpisah; unggah tekstur di render thread. Index 17 = font Minecraft bawaan.
 */
public final class LyricFont {
  public static final String[] NAMES = {"Righteous", "Poppins", "Lobster", "Caveat Brush", "Bebas Neue", "Fredoka", "Comfortaa", "Pacifico", "Yellowtail", "Damion", "Marck Script", "Courgette", "Norican", "Grand Hotel", "Yesteryear", "Quicksand", "Outfit Bold", "Minecraft"};
  private static final String[] FILES = {"righteous", "poppins", "lobster", "caveatbrush", "bebasneue", "fredoka", "comfortaa", "pacifico", "yellowtail", "damion", "marckscript", "courgette", "norican", "grandhotel", "yesteryear", "quicksand", "outfit"};
  public static final int MC = 17, PX = 96, K = 12;
  private static final Font[] fonts = new Font[17]; private static final boolean[] tried = new boolean[17];
  public static final class Entry { public final String key; public volatile byte[] png; public volatile boolean failed; public int w, h, pad; public int[] cx; public Identifier id; Entry(String k) { key = k; } }
  private static final Map<String, Entry> cache = new LinkedHashMap<>(64, .75f, true) {
    @Override protected boolean removeEldestEntry(Map.Entry<String, Entry> e) { if (size() > 48) { if (e.getValue().id != null) TexBackend.destroy(e.getValue().id); return true; } return false; }
  };
  private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "minefy-font"); t.setDaemon(true); return t; });
  public static synchronized Font font(int i) {
    if (i < 0 || i >= 17) return null;
    if (!tried[i]) { tried[i] = true; try (InputStream in = LyricFont.class.getResourceAsStream("/assets/minefy/fonts/" + FILES[i] + ".ttf")) { if (in != null) fonts[i] = Font.createFont(Font.TRUETYPE_FONT, in); } catch (Throwable e) { MinefyClient.LOG.warn("Font {} gagal dimuat: {}", NAMES[i], e.toString()); } }
    return fonts[i];
  }
  public static boolean available(int i) { return i == MC || (TexBackend.AVAILABLE && font(i) != null); }
  public static int missing() { int n = 0; for (int i = 0; i < 17; i++) if (font(i) == null) n++; return n; }
  /** Selalu mengembalikan Entry; gambar siap bila entry.id != null, gagal bila entry.failed (pakai font Minecraft). */
  public static Entry get(String text, int font, int theme, int fx, boolean bold, float t0, float t1) {
    String key = font + "|" + theme + "|" + fx + "|" + bold + "|" + Math.round(t0 * 100) + "|" + Math.round(t1 * 100) + "|" + text; Entry e = cache.get(key);
    if (e == null) { final Entry ne = new Entry(key); cache.put(key, ne); POOL.submit(() -> render(ne, text, font, theme, fx, bold, t0, t1)); return ne; }
    if (e.png != null && e.id == null && !e.failed) { e.id = TexBackend.create("t" + Integer.toHexString(key.hashCode()), e.png); e.png = null; if (e.id == null) e.failed = true; }
    return e;
  }
  private static Color rgb(int c, int a) { return new Color(c >> 16 & 255, c >> 8 & 255, c & 255, Math.max(0, Math.min(255, a))); }
  private static void render(Entry e, String text, int fi, int theme, int fx, boolean bold, float t0, float t1) {
    try {
      Font base = font(fi); if (base == null || text.isEmpty()) { e.failed = true; return; } float size = PX; Font f = base.deriveFont(bold ? Font.BOLD : Font.PLAIN, size); if (f.canDisplayUpTo(text) != -1) { e.failed = true; return; }
      FontRenderContext frc = new FontRenderContext(null, true, true); GlyphVector gv = f.createGlyphVector(frc, text); double adv = gv.getLogicalBounds().getWidth();
      if (adv > 3500) { size = (float) (size * 3500 / adv); f = f.deriveFont(size); gv = f.createGlyphVector(frc, text); adv = gv.getLogicalBounds().getWidth(); }
      if (gv.getNumGlyphs() != text.length()) { e.failed = true; return; }
      int pad = (fx == 3 ? 40 : fx == 0 ? 30 : fx == 1 ? 14 : 16); LineMetrics lm = f.getLineMetrics(text, frc); int w = (int) Math.ceil(adv) + pad * 2, h = (int) Math.ceil(lm.getAscent() + lm.getDescent()) + pad * 2;
      BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D g = img.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON); g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      Shape shape = gv.getOutline(pad, pad + lm.getAscent()); int mid = FloatingLyrics.color(theme, (t0 + t1) / 2), dk = FloatingLyrics.contrast(mid);
      float[] fr = {0f, .25f, .5f, .75f, 1f}; Color[] cols = new Color[5]; for (int i = 0; i < 5; i++) cols[i] = rgb(FloatingLyrics.color(theme, t0 + (t1 - t0) * fr[i]), 255);
      if (fx == 0) { g.setStroke(new BasicStroke(1f)); g.translate(3, 3); g.setColor(rgb(dk, 70)); g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(shape); g.translate(-3, -3); for (int k = 5; k >= 1; k--) { g.setStroke(new BasicStroke(k * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(rgb(mid, 14)); g.draw(shape); } }
      else if (fx == 1) { g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(rgb(dk, 235)); g.draw(shape); }
      else if (fx == 2) { g.translate(6, 6); g.setColor(rgb(dk, 120)); g.fill(shape); g.translate(-3, -3); g.setColor(rgb(dk, 90)); g.fill(shape); g.translate(-3, -3); }
      else { for (int k = 8; k >= 1; k--) { g.setStroke(new BasicStroke(k * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(rgb(mid, 8)); g.draw(shape); } }
      if (adv > 1) g.setPaint(new LinearGradientPaint(new Point2D.Float(pad, 0), new Point2D.Float((float) (pad + adv), 0), fr, cols)); else g.setColor(cols[0]); g.fill(shape); g.dispose();
      int n = text.length(); int[] cx = new int[n + 1]; for (int i = 0; i <= n; i++) cx[i] = (int) Math.round(gv.getGlyphPosition(i).getX() + pad);
      ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(img, "png", bo); e.w = w; e.h = h; e.pad = pad; e.cx = cx; e.png = bo.toByteArray();
    } catch (Throwable t) { e.failed = true; }
  }
}
