package com.minefy;
import java.util.HashMap;
import java.util.Map;
/** Interpolasi halus berbasis waktu untuk hover, toggle, scroll, dan transisi buka/tutup. */
public final class Anim {
  private static final Map<String, Float> V = new HashMap<>(); private static long last = System.nanoTime(); private static float dt = .016f; public static float speed = 1f;
  public static void frame() { long n = System.nanoTime(); if (n - last < 2_000_000L) return; dt = Math.min(.05f, (n - last) / 1e9f); last = n; }
  public static float to(String k, float t, float sp) { float v = V.getOrDefault(k, t); v += (t - v) * (1f - (float) Math.exp(-sp * speed * dt)); if (Math.abs(t - v) < .002f) v = t; V.put(k, v); return v; }
  public static void set(String k, float v) { V.put(k, v); }
  public static float get(String k) { return V.getOrDefault(k, 0f); }
  public static float ease(float t) { t = Math.max(0, Math.min(1, t)); return 1 - (1 - t) * (1 - t) * (1 - t); }
}
