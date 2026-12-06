package com.minefy;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.*;
public class Track {
  public record Line(double time, String text) {}
  private static final int[][] PAL = {{0xC7CCD4,0x6F7A8C},{0xF3D9B0,0xC47F4B},{0xE6ECEF,0x8AA0AD},{0x9AA5B2,0x2E3745},{0xD9D9D6,0x7B7B78}};
  public final File file; public final String title, artist, album, base, playlist; public final double duration; public final int c1, c2;
  public volatile List<Line> lyrics = List.of(); public volatile String status = ""; private boolean fetching;
  public Track(File f, String playlist) throws Exception {
    file = f; this.playlist = playlist; base = f.getName().replaceAll("\\.[^.]+$", ""); int i = base.indexOf(" - ");
    String[] m = f.getName().toLowerCase().endsWith(".mp3") ? Meta.id3(f) : new String[3];
    String fa = i > 0 ? base.substring(0, i).trim() : "Unknown artist", ft = i > 0 ? base.substring(i + 3).trim() : base;
    artist = m[1] != null ? m[1] : fa; title = m[0] != null ? m[0] : ft; album = m[2] != null ? m[2] : "";
    duration = Pcm.duration(f); int[] p = PAL[Math.floorMod(base.hashCode(), PAL.length)]; c1 = p[0]; c2 = p[1]; lyrics = parseLrc(lrc());
  }
  public File lrc() { return new File(file.getParentFile(), base + ".lrc"); }
  public void ensureLyrics() { if (!lyrics.isEmpty() || fetching) return; fetching = true; status = "searching"; LyricFetcher.fetch(this); }
  static List<Line> parseLrc(File f) {
    List<Line> out = new ArrayList<>();
    try {
      Pattern ts = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
      for (String l : Files.readAllLines(f.toPath())) {
        Matcher m = ts.matcher(l); List<Double> times = new ArrayList<>(); int end = 0;
        while (m.find()) { times.add(Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2))); end = m.end(); }
        String text = l.substring(end).trim(); if (!text.isEmpty()) for (double t : times) out.add(new Line(t, text));
      }
    } catch (Exception ignored) {}
    out.sort(Comparator.comparingDouble(Line::time)); return out;
  }
  public int lineAt(double t, boolean sync) {
    List<Line> L = lyrics; if (L.isEmpty()) return -1; if (!sync) return (int) (t / 5) % L.size();
    int idx = -1; for (int i = 0; i < L.size(); i++) if (L.get(i).time() <= t) idx = i; else break; return idx;
  }
  public String lineText(int i) { List<Line> L = lyrics; return i >= 0 && i < L.size() ? L.get(i).text() : ""; }
}
