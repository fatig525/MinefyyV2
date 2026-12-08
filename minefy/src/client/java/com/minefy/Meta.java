package com.minefy;
import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
/** Pembaca ID3v2.3/2.4 (MP3): judul, artis, album, dan gambar album (APIC) yang diperkecil jadi 32x32. */
public final class Meta {
  public static final int BIG = 192, SMALL = 64;
  public record Info(String title, String artist, String album, int[] art, byte[] big, byte[] small) {}
  public record Img(int[] px, byte[] big, byte[] small) {}
  private static int sync(byte[] b, int o) { return (b[o] & 127) << 21 | (b[o + 1] & 127) << 14 | (b[o + 2] & 127) << 7 | (b[o + 3] & 127); }
  private static int be(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | (b[o + 3] & 255); }
  public static Info read(File f) {
    String[] r = new String[3]; Img img = null;
    try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
      byte[] h = new byte[10]; in.readFully(h); int ver = h[3]; if (h[0] != 'I' || h[1] != 'D' || h[2] != '3' || ver < 3) return new Info(null, null, null, null, null, null);
      int size = Math.min(sync(h, 6), 12 << 20); byte[] tag = new byte[size]; in.readFully(tag); int p = 0;
      while (p + 10 <= tag.length) {
        String id = new String(tag, p, 4, StandardCharsets.ISO_8859_1); if (id.charAt(0) == 0) break; int fs = ver == 4 ? sync(tag, p + 4) : be(tag, p + 4); p += 10; if (fs <= 0 || p + fs > tag.length) break;
        int idx = id.equals("TIT2") ? 0 : id.equals("TPE1") ? 1 : id.equals("TALB") ? 2 : -1;
        if (idx >= 0) { int enc = tag[p]; Charset cs = enc == 1 ? StandardCharsets.UTF_16 : enc == 2 ? StandardCharsets.UTF_16BE : enc == 3 ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1; String s = new String(tag, p + 1, fs - 1, cs).replace("\0", "").trim(); if (!s.isEmpty()) r[idx] = s; }
        else if (id.equals("APIC") && img == null) {
          int end = p + fs, enc = tag[p], q = p + 1; while (q < end && tag[q] != 0) q++; q += 2;
          if (enc == 1 || enc == 2) { while (q + 1 < end && !(tag[q] == 0 && tag[q + 1] == 0)) q += 2; q += 2; } else { while (q < end && tag[q] != 0) q++; q++; }
          if (q < end) img = decodeAll(Arrays.copyOfRange(tag, q, end));
        }
        p += fs;
      }
    } catch (Throwable ignored) {}
    return new Info(r[0], r[1], r[2], img == null ? null : img.px(), img == null ? null : img.big(), img == null ? null : img.small());
  }
  public static int[] decode(byte[] data) { Img i = decodeAll(data); return i == null ? null : i.px(); }
  /** Gambar album: pixel-art 32x32 (cadangan) + PNG HD persegi bersudut membulat (192 dan 64 px). */
  public static Img decodeAll(byte[] data) {
    try {
      BufferedImage src = ImageIO.read(new ByteArrayInputStream(data)); if (src == null) return null; int W = src.getWidth(), H = src.getHeight(), s = Math.min(W, H); BufferedImage sq = src.getSubimage((W - s) / 2, (H - s) / 2, s, s);
      int[] px = new int[32 * 32]; for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) px[y * 32 + x] = 0xFF000000 | (sq.getRGB(Math.min(s - 1, (int) ((x + .5) * s / 32)), Math.min(s - 1, (int) ((y + .5) * s / 32))) & 0xFFFFFF);
      return new Img(px, rounded(sq, BIG), rounded(sq, SMALL));
    } catch (Throwable e) { return null; }
  }
  private static BufferedImage scale(BufferedImage in, int s) { BufferedImage o = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(in, 0, 0, s, s, null); g.dispose(); return o; }
  private static byte[] rounded(BufferedImage src, int S) throws Exception {
    BufferedImage cur = src; while (cur.getWidth() / 2 >= S) cur = scale(cur, cur.getWidth() / 2);
    BufferedImage out = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB); Graphics2D g = out.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    g.setComposite(AlphaComposite.Src); g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Float(0, 0, S, S, S * .24f, S * .24f)); g.setComposite(AlphaComposite.SrcIn); g.drawImage(cur, 0, 0, S, S, null); g.dispose();
    ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(out, "png", bo); return bo.toByteArray();
  }
}
