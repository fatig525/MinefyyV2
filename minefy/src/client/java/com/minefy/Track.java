package com.minefy;
import java.io.File;
import java.nio.file.Files;
import net.minecraft.util.Identifier;
import java.util.*;
import java.util.regex.*;
/** Satu lagu: file lokal, atau lagu "remote" (dari Spotify) yang hanya punya metadata + lirik. */
public class Track {
  /** ws = waktu mulai per karakter (detik, relatif terhadap awal baris) bila lirik word-by-word tersedia, selain itu null. */
  public record Line(double time, String text, float[] ws) {}
  private static final int[][] PAL = {{0xC7CCD4,0x6F7A8C},{0xF3D9B0,0xC47F4B},{0xE6ECEF,0x8AA0AD},{0x9AA5B2,0x2E3745},{0xD9D9D6,0x7B7B78}};
  public final File file; public final String title, artist, album, base, playlist; public volatile int[] art; public volatile byte[] pngBig, pngSmall; private Identifier idBig, idSmall; private static int N; private final int uid = N++; public final double duration; public final int c1, c2; private final File lrcFile;
  public volatile List<Line> lyrics = List.of(); public volatile String status = ""; private boolean fetching;
  public Track(File f, String playlist) throws Exception {
    file = f; this.playlist = playlist; base = f.getName().replaceAll("\\.[^.]+$", ""); int i = base.indexOf(" - ");
    Meta.Info m = f.getName().toLowerCase().endsWith(".mp3") ? Meta.read(f) : new Meta.Info(null, null, null, null, null, null);
    String fa = i > 0 ? base.substring(0, i).trim() : "Unknown artist", ft = i > 0 ? base.substring(i + 3).trim() : base;
    artist = m.artist() != null ? m.artist() : fa; title = m.title() != null ? m.title() : ft; album = m.album() != null ? m.album() : ""; art = m.art(); pngBig = m.big(); pngSmall = m.small();
    duration = Pcm.duration(f); int[] p = PAL[Math.floorMod(base.hashCode(), PAL.length)]; c1 = p[0]; c2 = p[1]; lrcFile = new File(f.getParentFile(), base + ".lrc"); lyrics = parseLrc(lrcFile);
  }
  private Track(String title, String artist, String album, double dur) {
    file = null; playlist = ""; this.title = title; this.artist = artist; this.album = album; duration = dur; base = (artist + " - " + title).replaceAll("[\\\\/:*?\"<>|]", "_");
    int[] p = PAL[Math.floorMod(base.hashCode(), PAL.length)]; c1 = p[0]; c2 = p[1]; lrcFile = new File(MusicPlayer.lyricsDir(), base + ".lrc"); lyrics = parseLrc(lrcFile);
  }
  public static Track remote(String title, String artist, String album, double dur) { return new Track(title, artist, album, dur); }
  public void setArt(int[] px, byte[] big, byte[] small) { release(); pngBig = big; pngSmall = small; art = px; }
  /** Tekstur HD (dibuat malas di render thread). null bila mesin tekstur mati atau tidak ada gambar. */
  public Identifier hd(boolean big) {
    if (!TexBackend.AVAILABLE) return null; byte[] png = big ? pngBig : pngSmall; if (png == null) return null; Identifier id = big ? idBig : idSmall;
    if (id == null) { id = TexBackend.create("c" + uid + (big ? "b" : "s"), png); if (id == null) { if (big) pngBig = null; else pngSmall = null; return null; } if (big) idBig = id; else idSmall = id; }
    return id;
  }
  public void release() { if (idBig != null) { TexBackend.destroy(idBig); idBig = null; } if (idSmall != null) { TexBackend.destroy(idSmall); idSmall = null; } }
  public boolean isRemote() { return file == null; }
  public File lrc() { return lrcFile; }
  public boolean hasWords() { for (Line l : lyrics) if (l.ws() != null) return true; return false; }
  public void ensureLyrics() { if (!lyrics.isEmpty() || fetching) return; fetching = true; status = "searching"; LyricFetcher.fetch(this, MusicPlayer.I.cfg.lyricSource); }
  public void refetch(int source) { fetching = true; status = "searching"; lyrics = List.of(); LyricFetcher.fetch(this, source); }
  static List<Line> parseLrc(File f) {
    List<Line> out = new ArrayList<>();
    try {
      Pattern ts = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]"), wt = Pattern.compile("<(\\d+):(\\d+(?:\\.\\d+)?)>");
      for (String l : Files.readAllLines(f.toPath())) {
        Matcher m = ts.matcher(l); List<Double> times = new ArrayList<>(); int end = 0;
        while (m.find()) { times.add(Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2))); end = m.end(); }
        if (times.isEmpty()) continue; String raw = l.substring(end); String text = raw.trim(); float[] ws = null;
        if (raw.contains("<")) {
          double lt = times.get(0), cur = lt; StringBuilder sb = new StringBuilder(); List<Float> st = new ArrayList<>(); int last = 0; Matcher w = wt.matcher(raw);
          while (w.find()) { for (char ch : raw.substring(last, w.start()).toCharArray()) { sb.append(ch); st.add((float) (cur - lt)); } cur = Integer.parseInt(w.group(1)) * 60 + Double.parseDouble(w.group(2)); last = w.end(); }
          for (char ch : raw.substring(last).toCharArray()) { sb.append(ch); st.add((float) (cur - lt)); }
          String full = sb.toString(); int a = 0, b = full.length(); while (a < b && full.charAt(a) == ' ') a++; while (b > a && full.charAt(b - 1) == ' ') b--;
          text = full.substring(a, b); ws = new float[b - a]; for (int i = a; i < b; i++) ws[i - a] = st.get(i);
        }
        if (!text.isEmpty()) for (double t : times) out.add(new Line(t, text, ws));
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
