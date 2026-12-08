package com.minefy;
import net.fabricmc.loader.api.FabricLoader;
import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
/** MusicManager: library lokal, queue, favorites, recent, kontrol pemutaran, dan mode "ikuti Spotify". */
public class MusicPlayer {
  public static final MusicPlayer I = new MusicPlayer();
  public final List<Track> tracks = new CopyOnWriteArrayList<>(); public final LinkedList<Integer> recent = new LinkedList<>(); private final Set<String> known = ConcurrentHashMap.newKeySet();
  public final AudioEngine audio = new AudioEngine(); public final SpotifyBridge sp = SpotifyBridge.I; public Config cfg = Config.load();
  public volatile int cur = -1; public volatile boolean playing, loaded, shuffle, repeat, scanning, forceLocal; public String query = ""; public int tab = 1, view, source = cfg.source;
  public volatile Track spot; private long spotStamp = -1, forceAt; private int lastVol = -1; private long volIgnore; private long lastArtStamp = -1; private boolean bridgeOn, wasSpot;
  private final Random rnd = new Random();
  public static File musicDir() { File d = FabricLoader.getInstance().getConfigDir().resolve("minefy/music").toFile(); d.mkdirs(); return d; }
  public static File lyricsDir() { File d = FabricLoader.getInstance().getConfigDir().resolve("minefy/lyrics").toFile(); d.mkdirs(); return d; }
  public boolean spotMode() { return cfg.followSpotify && sp.session && !forceLocal && spot != null; }
  public void scan() {
    if (scanning) return; scanning = true;
    Thread t = new Thread(() -> {
      try { scanDir(musicDir(), ""); if (recent.isEmpty()) for (String n : cfg.recent) for (int i = 0; i < tracks.size(); i++) if (tracks.get(i).file.getName().equals(n)) { recent.add(i); break; } }
      finally { scanning = false; }
    }, "minefy-scan");
    t.setDaemon(true); t.start();
  }
  private void scanDir(File dir, String pl) {
    File[] fs = dir.listFiles(); if (fs == null) return; Arrays.sort(fs);
    for (File f : fs) {
      if (f.isDirectory()) { if (pl.isEmpty()) scanDir(f, f.getName()); continue; }
      String l = f.getName().toLowerCase(); if (!(l.endsWith(".mp3") || l.endsWith(".wav"))) continue;
      if (!known.add(f.getAbsolutePath())) continue;
      try { tracks.add(new Track(f, pl)); if (cur < 0) cur = 0; } catch (Throwable e) { MinefyClient.LOG.warn("Lewati {}: {}", f.getName(), e.toString()); }
    }
  }
  public Track track() { if (spotMode()) return spot; int c = cur; return c >= 0 && c < tracks.size() ? tracks.get(c) : null; }
  public boolean isFav(Track t) { return t.file != null && cfg.favorites.contains(t.file.getName()); }
  public void toggleFav(Track t) { if (t.file == null) return; if (!cfg.favorites.remove(t.file.getName())) cfg.favorites.add(t.file.getName()); cfg.save(); }
  public float level() { if (spotMode()) return playing ? .3f + .35f * (float) Math.abs(Math.sin(System.currentTimeMillis() / 170.0)) : 0f; return audio.level; }
  public void select(int i) {
    if (tracks.isEmpty()) return;
    if (cfg.followSpotify && sp.session) { if (sp.playing && !forceLocal) sp.cmd("pause"); forceLocal = true; forceAt = System.currentTimeMillis(); }
    cur = Math.floorMod(i, tracks.size()); playing = cfg.player; loaded = true;
    recent.remove((Integer) cur); recent.addFirst(cur); while (recent.size() > 8) recent.removeLast();
    Track t = tracks.get(cur); cfg.recent.remove(t.file.getName()); cfg.recent.add(0, t.file.getName()); while (cfg.recent.size() > 8) cfg.recent.remove(cfg.recent.size() - 1); cfg.save();
    t.ensureLyrics(); audio.play(t.file, 0, !playing);
  }
  public void stop() { audio.halt(); playing = false; loaded = false; }
  public void toggle() { if (spotMode()) { sp.toggle(); playing = sp.playing; return; } if (!cfg.player || track() == null) return; if (!loaded) { select(cur); return; } playing = !playing; audio.setPaused(!playing); }
  public void next() { if (spotMode()) { sp.cmd("next"); return; } select(shuffle && tracks.size() > 1 ? rnd.nextInt(tracks.size()) : cur + 1); }
  public void prev() { if (spotMode()) { sp.cmd("prev"); return; } if (position() > 4) seek(0); else select(cur - 1); }
  public void seek(double s) { if (spotMode()) { sp.cmd("seek " + String.format(Locale.ROOT, "%.2f", Math.max(0, s))); return; } Track t = track(); if (t != null && loaded) audio.play(t.file, Math.max(0, Math.min(s, t.duration - 0.5)), !playing); }
  public double position() { if (spotMode()) return sp.position(); return loaded ? audio.position() : 0; }
  private void syncVolume() {
    long now = System.currentTimeMillis();
    if (lastVol != cfg.volume) { if (lastVol >= 0) { sp.setVolume(cfg.volume / 100f); volIgnore = now + 2500; } lastVol = cfg.volume; return; }
    if (sp.volume >= 0 && now > volIgnore) { int bv = Math.round(sp.volume * 100); if (Math.abs(bv - cfg.volume) >= 2) { cfg.volume = bv; lastVol = bv; } }
  }
  public void tick() {
    audio.setVolume(cfg.volume / 100f);
    if (cfg.followSpotify && !bridgeOn) { bridgeOn = true; sp.start(); } else if (!cfg.followSpotify && bridgeOn) { bridgeOn = false; sp.stop(); }
    if (sp.session && sp.trackStamp != spotStamp) { spotStamp = sp.trackStamp; if (spot != null) spot.release(); spot = Track.remote(sp.title, sp.artist, sp.album, sp.dur); lastArtStamp = -1; spot.ensureLyrics(); }
    Track s = spot; if (s != null && sp.artStamp != lastArtStamp) { lastArtStamp = sp.artStamp; s.setArt(sp.art, sp.artBig, sp.artSmall); }
    if (forceLocal && sp.session && sp.playing && System.currentTimeMillis() - forceAt > 2500) { forceLocal = false; audio.halt(); }
    boolean sm = spotMode();
    if (sm) { playing = sp.playing; loaded = true; wasSpot = true; syncVolume(); return; }
    if (wasSpot) { wasSpot = false; loaded = false; playing = false; lastVol = -1; }
    if (!cfg.player && playing) { playing = false; audio.setPaused(true); }
    if (loaded && audio.hasFailed()) { stop(); return; }
    if (loaded && playing && audio.isFinished()) { if (repeat) select(cur); else next(); }
  }
  /** mode: 0 semua, 1 recent, 2 favorites, 3 hanya yang ada di playlist (subfolder). Query memfilter judul/artis/album/playlist. */
  public List<Integer> list(int mode) {
    List<Integer> out = new ArrayList<>(), src = new ArrayList<>(); String q = query.toLowerCase().trim(); int n = tracks.size();
    if (mode == 1) { for (int i : recent) if (i < n) src.add(i); } else for (int i = 0; i < n; i++) src.add(i);
    for (int i : src) { Track t = tracks.get(i); if (mode == 2 && !isFav(t)) continue; if (mode == 3 && t.playlist.isEmpty()) continue; if (q.isEmpty() || (t.title + " " + t.artist + " " + t.album + " " + t.playlist).toLowerCase().contains(q)) out.add(i); }
    return out;
  }
}
