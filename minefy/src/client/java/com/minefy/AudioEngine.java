package com.minefy;
import javax.sound.sampled.*;
import java.io.File;
/** Pemutar audio di thread terpisah: pause, seek, volume, level untuk visualizer, dan halt yang menutup line audio. */
public class AudioEngine {
  private volatile SourceDataLine line; private Thread thread; private volatile boolean paused, finished, failed; private volatile long gen; private double offset; private File file;
  public volatile float level; private volatile float volume = 1f; private float applied = -1;
  public synchronized void play(File f, double from, boolean startPaused) {
    halt(); file = f; offset = from; paused = startPaused; finished = false; failed = false; final long g = gen;
    thread = new Thread(() -> run(g), "minefy-audio"); thread.setDaemon(true); thread.start();
  }
  private void run(long g) {
    SourceDataLine l = null;
    try (Pcm in = Pcm.open(file, offset)) {
      AudioFormat d = in.format(); l = AudioSystem.getSourceDataLine(d); int fs = d.getFrameSize(), bsz = (int) (d.getSampleRate() * fs / 5); bsz -= bsz % fs; l.open(d, bsz);
      synchronized (this) { if (g != gen) return; line = l; applied = -1; } applyVolume(l);
      if (!paused) l.start();
      byte[] buf = new byte[4096]; int n;
      while (g == gen && (n = in.read(buf)) > 0) {
        while (paused && g == gen) { level = 0; Thread.sleep(25); }
        if (g != gen) break; n -= n % fs; l.write(buf, 0, n); meter(buf, n); if (applied != volume) applyVolume(l);
      }
      if (g == gen) { l.drain(); finished = true; }
    } catch (Exception e) { if (g == gen) { failed = true; MinefyClient.LOG.warn("Gagal memutar {}: {}", file.getName(), e.toString()); } }
    finally { level = 0; if (l != null) try { l.stop(); l.flush(); l.close(); } catch (Exception ignored) {} }
  }
  private void meter(byte[] b, int n) { long sum = 0; int cnt = 0; for (int i = 0; i + 1 < n; i += 8) { int s = (b[i + 1] << 8) | (b[i] & 255); sum += (long) s * s; cnt++; } float r = cnt == 0 ? 0 : (float) Math.sqrt(sum / (double) cnt) / 12000f; level = Math.min(1f, Math.max(r, level * .8f)); }
  private void applyVolume(SourceDataLine l) {
    try { if (l.isControlSupported(FloatControl.Type.MASTER_GAIN)) { FloatControl c = (FloatControl) l.getControl(FloatControl.Type.MASTER_GAIN); float v = volume; float db = v <= .001f ? c.getMinimum() : (float) (20 * Math.log10(v)); c.setValue(Math.max(c.getMinimum(), Math.min(c.getMaximum(), db))); } applied = volume; } catch (Exception ignored) { applied = volume; }
  }
  public void setVolume(float v) { volume = Math.max(0f, Math.min(1f, v)); }
  public void setPaused(boolean p) { paused = p; SourceDataLine l = line; if (l != null) try { if (p) l.stop(); else l.start(); } catch (Exception ignored) {} }
  public double position() { SourceDataLine l = line; return l == null ? offset : offset + l.getMicrosecondPosition() / 1_000_000.0; }
  public boolean isFinished() { return finished; }
  public boolean hasFailed() { return failed; }
  public synchronized void halt() {
    gen++; level = 0; SourceDataLine l = line; line = null; if (l != null) try { l.stop(); l.flush(); l.close(); } catch (Exception ignored) {}
    if (thread != null) { thread.interrupt(); thread = null; }
  }
}
