package com.minefy;
import com.google.gson.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
/** Mengambil lirik tersinkron dari LRCLIB (lrclib.net) di background, lalu menyimpannya sebagai .lrc di samping lagu. */
public final class LyricFetcher {
  private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
  private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
  private static String clean(String s) { return s.replaceAll("\\(.*?\\)|\\[.*?\\]", " ").replaceAll("(?i)\\b(official|lyrics?|audio|video|hd|hq|mv)\\b", " ").replaceAll("\\s+", " ").trim(); }
  private static String get(String url) throws Exception {
    HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "MINEFY/1.0 (Minecraft mod)").timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
    return r.statusCode() == 200 ? r.body() : null;
  }
  private static String synced(JsonObject o) { return o.has("syncedLyrics") && !o.get("syncedLyrics").isJsonNull() && !o.get("syncedLyrics").getAsString().isBlank() ? o.get("syncedLyrics").getAsString() : null; }
  public static void fetch(Track t) {
    Thread th = new Thread(() -> {
      try {
        String title = clean(t.title), artist = t.artist.equals("Unknown artist") ? "" : clean(t.artist), res = null, body;
        if (!artist.isEmpty() && (body = get("https://lrclib.net/api/get?artist_name=" + enc(artist) + "&track_name=" + enc(title))) != null) res = synced(JsonParser.parseString(body).getAsJsonObject());
        if (res == null && (body = get("https://lrclib.net/api/search?q=" + enc((artist + " " + title).trim()))) != null) for (JsonElement e : JsonParser.parseString(body).getAsJsonArray()) { String s = synced(e.getAsJsonObject()); if (s != null) { res = s; break; } }
        if (res != null) { Files.writeString(t.lrc().toPath(), res); t.lyrics = Track.parseLrc(t.lrc()); t.status = ""; } else t.status = "none";
      } catch (Exception e) { t.status = "none"; MinefyClient.LOG.warn("Lirik gagal diambil: {}", e.toString()); }
    }, "minefy-lyrics");
    th.setDaemon(true); th.start();
  }
}
