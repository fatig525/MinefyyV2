package com.minefy;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
/** Membaca info hardware tiap 2 detik di thread sendiri, hanya saat halaman SPEC dibuka. Data yang tidak tersedia tetap -1 (ditampilkan N/A). */
public final class HardwareMonitor {
  public static final HardwareMonitor I = new HardwareMonitor();
  public volatile String cpuName = "N/A", gpuName = "N/A"; public volatile double cpuUse = -1, cpuTemp = -1, gpuUse = -1, gpuTemp = -1, vramUsed = -1, vramTotal = -1, ramTotal = -1, ramUsed = -1;
  public boolean gpuInit; private volatile long wantUntil; private Thread th; private boolean noNvidia;
  public synchronized void request() { wantUntil = System.currentTimeMillis() + 3000; if (th == null) { th = new Thread(this::loop, "minefy-hw"); th.setDaemon(true); th.start(); } }
  private void loop() {
    try { cpuName = readCpuName(); while (true) { if (System.currentTimeMillis() < wantUntil) sample(); Thread.sleep(2000); } }
    catch (Throwable e) { synchronized (this) { th = null; } }
  }
  private void sample() {
    try {
      com.sun.management.OperatingSystemMXBean os = (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
      double l = os.getCpuLoad(); cpuUse = l >= 0 ? l * 100 : -1; ramTotal = os.getTotalMemorySize(); ramUsed = ramTotal - os.getFreeMemorySize();
    } catch (Throwable ignored) {}
    cpuTemp = linuxTemp();
    if (!noNvidia) try {
      Process p = new ProcessBuilder("nvidia-smi", "--query-gpu=utilization.gpu,temperature.gpu,memory.used,memory.total", "--format=csv,noheader,nounits").redirectErrorStream(true).start();
      String line = new BufferedReader(new InputStreamReader(p.getInputStream())).readLine(); p.waitFor(3, TimeUnit.SECONDS); p.destroy();
      String[] a = line == null ? new String[0] : line.split(",\\s*");
      if (a.length >= 4) { gpuUse = Double.parseDouble(a[0]); gpuTemp = Double.parseDouble(a[1]); vramUsed = Double.parseDouble(a[2]); vramTotal = Double.parseDouble(a[3]); } else noNvidia = true;
    } catch (Throwable e) { noNvidia = true; }
  }
  private static double linuxTemp() {
    try { for (int i = 0; i < 10; i++) { Path t = Path.of("/sys/class/thermal/thermal_zone" + i + "/type"); if (Files.exists(t) && Files.readString(t).contains("x86_pkg_temp")) return Double.parseDouble(Files.readString(Path.of("/sys/class/thermal/thermal_zone" + i + "/temp")).trim()) / 1000.0; } } catch (Throwable ignored) {}
    return -1;
  }
  private static String readCpuName() {
    String os = System.getProperty("os.name", "").toLowerCase();
    try {
      if (os.contains("win")) { Process p = new ProcessBuilder("powershell", "-NoProfile", "-Command", "(Get-CimInstance Win32_Processor | Select-Object -First 1).Name").redirectErrorStream(true).start(); String s = new BufferedReader(new InputStreamReader(p.getInputStream())).readLine(); p.waitFor(5, TimeUnit.SECONDS); if (s != null && !s.isBlank()) return s.trim(); String e = System.getenv("PROCESSOR_IDENTIFIER"); return e != null ? e : "N/A"; }
      if (os.contains("mac")) { Process p = new ProcessBuilder("sysctl", "-n", "machdep.cpu.brand_string").start(); String s = new BufferedReader(new InputStreamReader(p.getInputStream())).readLine(); return s != null ? s.trim() : "N/A"; }
      for (String l : Files.readAllLines(Path.of("/proc/cpuinfo"))) if (l.startsWith("model name")) return l.substring(l.indexOf(':') + 1).trim();
    } catch (Throwable ignored) {}
    return "N/A";
  }
}
