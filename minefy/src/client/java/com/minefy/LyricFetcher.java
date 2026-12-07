package com.minefy;
import com.google.gson.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.regex.*;
/** Mencari lirik di background. Sumber: 0 Auto (NetEase word-by-word dulu, lalu LRCLIB), 1 LRCLIB, 2 NetEase. Hasil disimpan sebagai .lrc (format enhanced bila ada timing per kata). */
public final class LyricFetcher {
  private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
  private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
  private static String clean(String s) { return s.replaceAll("\\(.*?\\)|\\[.*?\\]", " ").replaceAll("(?i)\\b(official|lyrics?|audio|video|hd|hq|mv)\\b", " ").replaceAll("\\s+", " ").trim(); }
  private static String get(String url) throws Exception {
    HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "MINEFY/1.0 (Minecraft mod)").header("Referer", "https://music.163.com/").timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
    return r.statusCode() == 200 ? r.body() : null;
  }
  private static String post(String url, String form) throws Exception {
    HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "Mozilla/5.0").header("Referer", "https://music.163.com/").header("Content-Type", "application/x-www-form-urlencoded").timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
    return r.statusCode() == 200 ? r.body() : null;
  }
  private static String synced(JsonObject o) { return o.has("syncedLyrics") && !o.get("syncedLyrics").isJsonNull() && !o.get("syncedLyrics").getAsString().isBlank() ? o.get("syncedLyrics").getAsString() : null; }
  static String lrclib(Track t) throws Exception {
    String title = clean(t.title), artist = t.artist.equals("Unknown artist") ? "" : clean(t.artist), res = null, body;
    if (!artist.isEmpty()) {
      String dur = t.duration > 0 ? "&duration=" + Math.round(t.duration) : "";
      if ((body = get("https://lrclib.net/api/get?artist_name=" + enc(artist) + "&track_name=" + enc(title) + dur)) != null) res = synced(JsonParser.parseString(body).getAsJsonObject());
      if (res == null && (body = get("https://lrclib.net/api/get?artist_name=" + enc(artist) + "&track_name=" + enc(title))) != null) res = synced(JsonParser.parseString(body).getAsJsonObject());
    }
    if (res == null && (body = get("https://lrclib.net/api/search?q=" + enc((artist + " " + title).trim()))) != null) for (JsonElement e : JsonParser.parseString(body).getAsJsonArray()) { String s = synced(e.getAsJsonObject()); if (s != null) { res = s; break; } }
    return res;
  }
  /** NetEase (API tidak resmi, bisa berubah): coba lirik per kata (yrc), jatuh ke lirik per baris bila tidak ada. */
  static String netease(Track t) throws Exception {
    String q = (clean(t.artist.equals("Unknown artist") ? "" : t.artist) + " " + clean(t.title)).trim();
    String body = post("https://music.163.com/api/search/get", "s=" + enc(q) + "&type=1&offset=0&limit=5"); if (body == null) return null;
    JsonObject root = JsonParser.parseString(body).getAsJsonObject(); if (!root.has("result") || !root.get("result").isJsonObject() || !root.getAsJsonObject("result").has("songs")) return null;
    long id = -1; double best = 1e9;
    for (JsonElement e : root.getAsJsonObject("result").getAsJsonArray("songs")) { JsonObject s = e.getAsJsonObject(); double d = s.has("duration") ? s.get("duration").getAsDouble() / 1000.0 : -1; double diff = t.duration > 0 && d > 0 ? Math.abs(d - t.duration) : 0; if (diff < best) { best = diff; id = s.get("id").getAsLong(); } }
    if (id < 0 || (t.duration > 0 && best > 6)) return null;
    String lyr = get("https://music.163.com/api/song/lyric/v1?id=" + id + "&lv=-1&kv=-1&tv=-1&yv=-1&rv=-1"); String r = fromNetease(lyr);
    if (r == null) r = fromNetease(get("https://music.163.com/api/song/lyric?id=" + id + "&lv=-1&kv=-1&tv=-1"));
    return r;
  }
  private static String fromNetease(String json) {
    if (json == null) return null;
    try {
      JsonObject j = JsonParser.parseString(json).getAsJsonObject();
      if (j.has("yrc") && j.get("yrc").isJsonObject() && j.getAsJsonObject("yrc").has("lyric")) { String y = j.getAsJsonObject("yrc").get("lyric").getAsString(); if (!y.isBlank()) { String e = yrcToLrc(y); if (e != null) return e; } }
      if (j.has("lrc") && j.get("lrc").isJsonObject() && j.getAsJsonObject("lrc").has("lyric")) { String l = j.getAsJsonObject("lrc").get("lyric").getAsString(); if (l.matches("(?s).*\\[\\d+:\\d+.*")) return l; }
    } catch (Exception ignored) {}
    return null;
  }
  private static String ts(double sec) { int m = (int) (sec / 60); return String.format(java.util.Locale.ROOT, "%02d:%05.2f", m, sec - m * 60); }
  /** Format yrc NetEase: [start,dur](ws,wd,0)kata... diubah ke enhanced LRC: [mm:ss.xx]<mm:ss.xx>kata */
  static String yrcToLrc(String y) {
    Pattern line = Pattern.compile("^\\[(\\d+),(\\d+)](.*)$"), piece = Pattern.compile("\\((\\d+),(\\d+),\\d+\\)([^(]*)"); StringBuilder sb = new StringBuilder(); int n = 0;
    for (String l : y.split("\n")) {
      Matcher m = line.matcher(l.trim()); if (!m.matches()) continue; Matcher p = piece.matcher(m.group(3)); StringBuilder ln = new StringBuilder("[" + ts(Long.parseLong(m.group(1)) / 1000.0) + "]"); boolean any = false;
      while (p.find()) { ln.append("<").append(ts(Long.parseLong(p.group(1)) / 1000.0)).append(">").append(p.group(3)); any = true; }
      if (any) { sb.append(ln).append("\n"); n++; }
    }
    return n > 0 ? sb.toString() : null;
  }
  public static void fetch(Track t, int source) {
    Thread th = new Thread(() -> {
      try {
        String res = null;
        if (source == 1) res = lrclib(t); else if (source == 2) res = netease(t);
        else { String ne = netease(t); if (ne != null && ne.contains("<")) res = ne; else { String lr = lrclib(t); res = lr != null ? lr : ne; } }
        if (res != null) { Files.createDirectories(t.lrc().getParentFile().toPath()); Files.writeString(t.lrc().toPath(), res); t.lyrics = Track.parseLrc(t.lrc()); t.status = t.lyrics.isEmpty() ? "none" : ""; } else t.status = "none";
      } catch (Exception e) { t.status = "none"; MinefyClient.LOG.warn("Lirik gagal diambil: {}", e.toString()); }
    }, "minefy-lyrics");
    th.setDaemon(true); th.start();
  }
}
