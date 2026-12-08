package com.minefy;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;
import java.util.Locale;
/**
 * Mengikuti aplikasi Spotify desktop TANPA Premium dan tanpa Web API: membaca sesi media Windows (SMTC) dan mengirim
 * perintah play/pause/next/prev/seek lewat sesi yang sama, serta mengatur volume aplikasi Spotify lewat Windows Core Audio.
 * Hanya Windows 10/11. Audio tetap diputar oleh Spotify; mod hanya mencerminkan dan mengontrol.
 */
public final class SpotifyBridge {
  public static final SpotifyBridge I = new SpotifyBridge();
  public volatile boolean session, playing; public volatile String title = "", artist = "", album = "", status = "Belum dimulai"; public volatile double dur; public volatile float volume = -1; public volatile long trackStamp; public volatile int[] art; public volatile byte[] artBig, artSmall; public volatile long artStamp;
  private volatile double basePos; private volatile long baseAt = System.nanoTime(); private Process proc, vproc; private Writer in, vin; private volatile boolean want;
  public static boolean supported() { return System.getProperty("os.name", "").toLowerCase().contains("win"); }
  public double position() { double p = basePos + (playing ? (System.nanoTime() - baseAt) / 1e9 : 0); return dur > 0 ? Math.min(p, dur) : p; }
  private static Process launch(Path script) throws IOException { return new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-File", script.toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start(); }
  private static void spawn(String name, Runnable r) { Thread t = new Thread(r, name); t.setDaemon(true); t.start(); }
  public synchronized void start() {
    want = true; if (!supported()) { status = "Hanya untuk Windows 10/11"; return; } if (proc != null && proc.isAlive()) return; status = "Menghubungkan...";
    try {
      Path dir = FabricLoader.getInstance().getConfigDir().resolve("minefy/bridge"); Files.createDirectories(dir); Path a = dir.resolve("spotify.ps1"), b = dir.resolve("volume.ps1");
      Files.writeString(a, SMTC, StandardCharsets.UTF_8); Files.writeString(b, VOL, StandardCharsets.UTF_8);
      final Process p1 = launch(a); proc = p1; in = new BufferedWriter(new OutputStreamWriter(p1.getOutputStream(), StandardCharsets.UTF_8)); spawn("minefy-smtc", () -> readState(p1));
      final Process p2 = launch(b); vproc = p2; vin = new BufferedWriter(new OutputStreamWriter(p2.getOutputStream(), StandardCharsets.UTF_8)); spawn("minefy-vol-r", () -> readVol(p2)); spawn("minefy-vol-w", () -> pollVol(p2));
    } catch (Exception e) { status = "Gagal: " + e.getMessage(); }
  }
  public synchronized void stop() { want = false; session = false; playing = false; if (proc != null) proc.destroy(); if (vproc != null) vproc.destroy(); proc = null; vproc = null; status = "Berhenti"; }
  public void reconnect() { stop(); title = ""; artist = ""; album = ""; status = "Menghubungkan..."; start(); }
  private void readState(Process p) {
    try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
      String line; while ((line = r.readLine()) != null) { try { handle(JsonParser.parseString(line).getAsJsonObject()); } catch (Exception ignored) {} }
    } catch (IOException ignored) {}
    if (p == proc) { session = false; status = want ? "Terputus (klik Reconnect)" : "Berhenti"; }
  }
  private void handle(JsonObject o) {
    String t = o.get("t").getAsString();
    if (t.equals("none")) { session = false; playing = false; status = "Spotify tidak terbuka"; }
    else if (t.equals("state")) {
      String nt = o.get("title").getAsString(), na = o.get("artist").getAsString(); boolean changed = !(nt.equals(title) && na.equals(artist));
      album = o.get("album").getAsString(); dur = o.get("dur").getAsDouble(); basePos = o.get("pos").getAsDouble(); baseAt = System.nanoTime(); playing = o.get("playing").getAsBoolean(); status = "Terhubung";
      if (changed) { title = nt; artist = na; art = null; artBig = null; artSmall = null; artStamp++; trackStamp++; } session = true;
    } else if (t.equals("art")) { try { Meta.Img im = Meta.decodeAll(Base64.getDecoder().decode(o.get("b64").getAsString())); if (im != null) { artBig = im.big(); artSmall = im.small(); art = im.px(); artStamp++; } } catch (Exception ignored) {} }
  }
  private void readVol(Process p) { try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) { String l; while ((l = r.readLine()) != null) if (l.startsWith("vol ")) try { volume = Float.parseFloat(l.substring(4).trim()); } catch (Exception ignored) {} } catch (IOException ignored) {} }
  private void pollVol(Process p) { try { while (p.isAlive() && want) { cmdV("get"); Thread.sleep(1500); } } catch (InterruptedException ignored) {} }
  public synchronized void cmd(String s) { try { if (in != null) { in.write(s + "\n"); in.flush(); } } catch (IOException ignored) {} }
  private synchronized void cmdV(String s) { try { if (vin != null) { vin.write(s + "\n"); vin.flush(); } } catch (IOException ignored) {} }
  public void setVolume(float v) { cmdV("set " + String.format(Locale.ROOT, "%.3f", Math.max(0f, Math.min(1f, v)))); }
  /** Toggle dengan pembaruan instan di sisi mod; status asli menyusul dari Spotify. */
  public void toggle() { basePos = position(); baseAt = System.nanoTime(); playing = !playing; cmd("toggle"); }

  private static final String SMTC = """
$ErrorActionPreference = 'SilentlyContinue'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) { $m = $asTaskGeneric.MakeGenericMethod($type); $t = $m.Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }
[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
[void][Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime]
[void][Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
function Out-Json($o) { [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress)); [Console]::Out.Flush() }
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$inp = New-Object System.IO.StreamReader([Console]::OpenStandardInput(), [Text.Encoding]::UTF8)
$cmdTask = $inp.ReadLineAsync()
$artKey = ''
while ($true) {
  $s = $null
  foreach ($x in $mgr.GetSessions()) { if ($x.SourceAppUserModelId -match 'Spotify') { $s = $x; break } }
  if ($cmdTask.IsCompleted) {
    $c = $cmdTask.Result
    if ($c -eq $null) { break }
    if ($s -ne $null) {
      if ($c -match '^toggle') { [void](Await ($s.TryTogglePlayPauseAsync()) ([bool])) }
      elseif ($c -match '^play') { [void](Await ($s.TryPlayAsync()) ([bool])) }
      elseif ($c -match '^pause') { [void](Await ($s.TryPauseAsync()) ([bool])) }
      elseif ($c -match '^next') { [void](Await ($s.TrySkipNextAsync()) ([bool])) }
      elseif ($c -match '^prev') { [void](Await ($s.TrySkipPreviousAsync()) ([bool])) }
      elseif ($c -match '^seek (.+)') { $sec = [double]::Parse($matches[1], [Globalization.CultureInfo]::InvariantCulture); [void](Await ($s.TryChangePlaybackPositionAsync([long]($sec * 10000000))) ([bool])) }
    }
    $cmdTask = $inp.ReadLineAsync()
  }
  if ($s -eq $null) { Out-Json @{ t = 'none' } }
  else {
    $props = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
    $pb = $s.GetPlaybackInfo(); $tl = $s.GetTimelineProperties()
    $playing = ($pb.PlaybackStatus -eq 'Playing')
    $pos = $tl.Position.TotalSeconds
    if ($playing) { $pos += ([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalSeconds }
    $dur = ($tl.EndTime - $tl.StartTime).TotalSeconds
    Out-Json @{ t = 'state'; title = [string]$props.Title; artist = [string]$props.Artist; album = [string]$props.AlbumTitle; playing = $playing; pos = $pos; dur = $dur }
    $key = [string]$props.Artist + '|' + [string]$props.Title
    if ($key -ne $artKey -and $props.Thumbnail -ne $null) {
      try {
        $st = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
        $rd = New-Object Windows.Storage.Streams.DataReader($st.GetInputStreamAt(0))
        [void](Await ($rd.LoadAsync([uint32]$st.Size)) ([uint32]))
        $bytes = New-Object byte[] ([int]$st.Size)
        $rd.ReadBytes($bytes)
        $artKey = $key
        Out-Json @{ t = 'art'; b64 = [Convert]::ToBase64String($bytes) }
      } catch { }
    }
  }
  Start-Sleep -Milliseconds 500
}
""";
  private static final String VOL = """
$ErrorActionPreference = 'SilentlyContinue'
Add-Type -TypeDefinition @'
using System;
using System.Diagnostics;
using System.Runtime.InteropServices;
[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] public class MMDeviceEnumeratorComObject { }
[ComImport, Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] public interface IMMDeviceEnumerator { int EnumAudioEndpoints(int f, int m, out IntPtr d); int GetDefaultAudioEndpoint(int f, int r, out IMMDevice d); }
[ComImport, Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] public interface IMMDevice { int Activate(ref Guid id, int ctx, IntPtr p, [MarshalAs(UnmanagedType.IUnknown)] out object o); }
[ComImport, Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] public interface IAudioSessionManager2 { int a(); int b(); int GetSessionEnumerator(out IAudioSessionEnumerator e); }
[ComImport, Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] public interface IAudioSessionEnumerator { int GetCount(out int c); int GetSession(int i, out IAudioSessionControl2 s); }
[ComImport, Guid("bfb7ff88-7239-4fc9-8fa2-07c950be9c6d"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] public interface IAudioSessionControl2 { int a1(); int a2(); int a3(); int a4(); int a5(); int a6(); int a7(); int a8(); int a9(); int b1(); int b2(); int GetProcessId(out int pid); int IsSystemSoundsSession(); int SetDuckingPreference(bool b); }
[ComImport, Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] public interface ISimpleAudioVolume { int SetMasterVolume(float l, ref Guid g); int GetMasterVolume(out float l); int SetMute(bool m, ref Guid g); int GetMute(out bool m); }
public static class AV {
  static ISimpleAudioVolume Find(string name) {
    IMMDeviceEnumerator en = (IMMDeviceEnumerator)new MMDeviceEnumeratorComObject(); IMMDevice dev; en.GetDefaultAudioEndpoint(0, 1, out dev);
    Guid iid = typeof(IAudioSessionManager2).GUID; object o; dev.Activate(ref iid, 23, IntPtr.Zero, out o);
    IAudioSessionEnumerator e; ((IAudioSessionManager2)o).GetSessionEnumerator(out e); int n; e.GetCount(out n);
    for (int i = 0; i < n; i++) { IAudioSessionControl2 c; e.GetSession(i, out c); int pid; c.GetProcessId(out pid);
      try { if (pid > 0 && Process.GetProcessById(pid).ProcessName.Equals(name, StringComparison.OrdinalIgnoreCase)) return (ISimpleAudioVolume)c; } catch { } }
    return null;
  }
  public static float Get(string name) { ISimpleAudioVolume v = Find(name); if (v == null) return -1; float l; v.GetMasterVolume(out l); return l; }
  public static void Set(string name, float l) { ISimpleAudioVolume v = Find(name); if (v == null) return; Guid g = Guid.Empty; v.SetMasterVolume(l, ref g); }
}
'@
$inv = [Globalization.CultureInfo]::InvariantCulture
while (($l = [Console]::In.ReadLine()) -ne $null) {
  if ($l -eq 'get') { [Console]::Out.WriteLine('vol ' + ([AV]::Get('Spotify')).ToString($inv)); [Console]::Out.Flush() }
  elseif ($l -like 'set *') { [AV]::Set('Spotify', [single]::Parse($l.Substring(4), $inv)) }
}
""";
}
