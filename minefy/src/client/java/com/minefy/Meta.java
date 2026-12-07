package com.minefy;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
/** Pembaca ID3v2.3/2.4 (MP3): judul, artis, album, dan gambar album (APIC) yang diperkecil jadi 32x32. */
public final class Meta {
  public record Info(String title, String artist, String album, int[] art) {}
  private static int sync(byte[] b, int o) { return (b[o] & 127) << 21 | (b[o + 1] & 127) << 14 | (b[o + 2] & 127) << 7 | (b[o + 3] & 127); }
  private static int be(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | (b[o + 3] & 255); }
  public static Info read(File f) {
    String[] r = new String[3]; int[] art = null;
    try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
      byte[] h = new byte[10]; in.readFully(h); int ver = h[3]; if (h[0] != 'I' || h[1] != 'D' || h[2] != '3' || ver < 3) return new Info(null, null, null, null);
      int size = Math.min(sync(h, 6), 12 << 20); byte[] tag = new byte[size]; in.readFully(tag); int p = 0;
      while (p + 10 <= tag.length) {
        String id = new String(tag, p, 4, StandardCharsets.ISO_8859_1); if (id.charAt(0) == 0) break; int fs = ver == 4 ? sync(tag, p + 4) : be(tag, p + 4); p += 10; if (fs <= 0 || p + fs > tag.length) break;
        int idx = id.equals("TIT2") ? 0 : id.equals("TPE1") ? 1 : id.equals("TALB") ? 2 : -1;
        if (idx >= 0) { int enc = tag[p]; Charset cs = enc == 1 ? StandardCharsets.UTF_16 : enc == 2 ? StandardCharsets.UTF_16BE : enc == 3 ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1; String s = new String(tag, p + 1, fs - 1, cs).replace("\0", "").trim(); if (!s.isEmpty()) r[idx] = s; }
        else if (id.equals("APIC") && art == null) {
          int end = p + fs, enc = tag[p], q = p + 1; while (q < end && tag[q] != 0) q++; q += 2;
          if (enc == 1 || enc == 2) { while (q + 1 < end && !(tag[q] == 0 && tag[q + 1] == 0)) q += 2; q += 2; } else { while (q < end && tag[q] != 0) q++; q++; }
          if (q < end) art = decode(Arrays.copyOfRange(tag, q, end));
        }
        p += fs;
      }
    } catch (Throwable ignored) {}
    return new Info(r[0], r[1], r[2], art);
  }
  public static int[] decode(byte[] data) {
    try {
      BufferedImage img = ImageIO.read(new ByteArrayInputStream(data)); if (img == null) return null; int W = img.getWidth(), H = img.getHeight(); int[] out = new int[32 * 32];
      for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) out[y * 32 + x] = 0xFF000000 | (img.getRGB(Math.min(W - 1, (int) ((x + .5) * W / 32)), Math.min(H - 1, (int) ((y + .5) * H / 32))) & 0xFFFFFF);
      return out;
    } catch (Throwable e) { return null; }
  }
}
