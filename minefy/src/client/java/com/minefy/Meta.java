package com.minefy;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.io.File;
/** Pembaca metadata ID3v2 (MP3): judul, artis, album. Hasil null bila tidak ada. */
public final class Meta {
  private static int sync(byte[] b, int o) { return (b[o] & 127) << 21 | (b[o + 1] & 127) << 14 | (b[o + 2] & 127) << 7 | (b[o + 3] & 127); }
  private static int be(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | (b[o + 3] & 255); }
  public static String[] id3(File f) {
    String[] r = new String[3];
    try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
      byte[] h = new byte[10]; in.readFully(h); if (h[0] != 'I' || h[1] != 'D' || h[2] != '3') return r;
      int size = Math.min(sync(h, 6), 1 << 21), ver = h[3]; byte[] tag = new byte[size]; in.readFully(tag); int p = 0;
      while (p + 10 <= tag.length) {
        String id = new String(tag, p, 4, StandardCharsets.ISO_8859_1); if (id.charAt(0) == 0) break; int fs = ver == 4 ? sync(tag, p + 4) : be(tag, p + 4); p += 10; if (fs <= 0 || p + fs > tag.length) break;
        int idx = id.equals("TIT2") ? 0 : id.equals("TPE1") ? 1 : id.equals("TALB") ? 2 : -1;
        if (idx >= 0) { int enc = tag[p]; Charset cs = enc == 1 ? StandardCharsets.UTF_16 : enc == 2 ? StandardCharsets.UTF_16BE : enc == 3 ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1; String s = new String(tag, p + 1, fs - 1, cs).replace("\0", "").trim(); if (!s.isEmpty()) r[idx] = s; }
        p += fs;
      }
    } catch (Exception ignored) {}
    return r;
  }
}
