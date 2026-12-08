package com.minefy;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;
/** Semua pengaturan tersimpan di config/minefy/config.json. Field lama dipertahankan (topBar = Dynamic Island). */
public class Config {
  public boolean player = true, lyrics3d = true, topBar = true, lyricsAnim = true, autoSync = true, visualizer = true;
  public int lyricMode = 1, lyricFont = 17, lyricAnimType = 2, lyricTheme = 1, lyricFx = 0, lyricSize = 100, lyricDist = 100, lyricOpacity = 100, lyricSource = 0; public boolean lyricBold = false, followSpotify = true;
  public int blur = 60, uiScale = 100, animSpeed = 100, volume = 80, source = 0;
  public List<String> favorites = new ArrayList<>(), recent = new ArrayList<>();
  private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("minefy/config.json"); }
  public static Config load() {
    try { Config c = new Gson().fromJson(Files.readString(file()), Config.class); if (c.favorites == null) c.favorites = new ArrayList<>(); if (c.recent == null) c.recent = new ArrayList<>(); return c; } catch (Exception e) { return new Config(); }
  }
  public void save() {
    try { Files.createDirectories(file().getParent()); Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(this)); } catch (Exception ignored) {}
  }
}
