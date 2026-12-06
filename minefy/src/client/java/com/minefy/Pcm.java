package com.minefy;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import javax.sound.sampled.*;
import java.io.*;
/** Sumber PCM 16-bit little-endian dari WAV atau MP3. (MP4/M4A menyusul dengan library yang terverifikasi.) */
public interface Pcm extends AutoCloseable {
  AudioFormat format();
  int read(byte[] b) throws Exception;
  @Override void close();
  static Pcm open(File f, double off) throws Exception {
    String n = f.getName().toLowerCase();
    if (n.endsWith(".mp3")) return new Mp3(f, off);
    return new Wav(f, off);
  }
  static double duration(File f) throws Exception {
    String n = f.getName().toLowerCase();
    if (n.endsWith(".mp3")) {
      double ms = 0; try (FileInputStream fi = new FileInputStream(f)) { Bitstream bs = new Bitstream(new BufferedInputStream(fi, 1 << 16)); Header h; while ((h = bs.readFrame()) != null) { ms += h.ms_per_frame(); bs.closeFrame(); } bs.close(); }
      return ms / 1000.0;
    }
    try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) { return in.getFrameLength() / in.getFormat().getFrameRate(); }
  }

  final class Wav implements Pcm {
    private final AudioInputStream in, raw; private final AudioFormat fmt;
    Wav(File f, double off) throws Exception {
      raw = AudioSystem.getAudioInputStream(f); AudioFormat b = raw.getFormat();
      fmt = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, b.getSampleRate(), 16, b.getChannels(), b.getChannels() * 2, b.getSampleRate(), false);
      in = AudioSystem.getAudioInputStream(fmt, raw); long skip = (long) (off * fmt.getFrameRate()) * fmt.getFrameSize();
      while (skip > 0) { long s = in.skip(skip); if (s <= 0) break; skip -= s; }
    }
    public AudioFormat format() { return fmt; }
    public int read(byte[] b) throws IOException { return in.read(b); }
    public void close() { try { in.close(); raw.close(); } catch (IOException ignored) {} }
  }

  final class Mp3 implements Pcm {
    private final Bitstream bs; private final javazoom.jl.decoder.Decoder dec = new javazoom.jl.decoder.Decoder(); private AudioFormat fmt; private byte[] buf = new byte[0]; private int pos, len;
    Mp3(File f, double off) throws Exception {
      bs = new Bitstream(new BufferedInputStream(new FileInputStream(f), 1 << 16)); double ms = 0, target = off * 1000; Header h;
      while (ms < target && (h = bs.readFrame()) != null) { ms += h.ms_per_frame(); bs.closeFrame(); }
      if (!fill()) throw new IOException("MP3 kosong atau rusak");
    }
    private boolean fill() throws Exception {
      Header h = bs.readFrame(); if (h == null) return false;
      SampleBuffer sb = (SampleBuffer) dec.decodeFrame(h, bs); bs.closeFrame(); int n = sb.getBufferLength(); short[] s = sb.getBuffer();
      if (fmt == null) fmt = new AudioFormat(sb.getSampleFrequency(), 16, sb.getChannelCount(), true, false);
      if (buf.length < n * 2) buf = new byte[n * 2]; for (int i = 0; i < n; i++) { buf[2 * i] = (byte) s[i]; buf[2 * i + 1] = (byte) (s[i] >> 8); } pos = 0; len = n * 2; return true;
    }
    public AudioFormat format() { return fmt; }
    public int read(byte[] b) throws Exception { while (pos >= len) if (!fill()) return -1; int n = Math.min(b.length, len - pos); System.arraycopy(buf, pos, b, 0, n); pos += n; return n; }
    public void close() { try { bs.close(); } catch (Exception ignored) {} }
  }
}
