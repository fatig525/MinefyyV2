package com.minefy;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class MinefyClient implements ClientModInitializer {
  public static final Logger LOG = LoggerFactory.getLogger("minefy");
  @Override public void onInitializeClient() {
    MusicPlayer p = MusicPlayer.I; p.scan(); KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("minefy", "main"));
    KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.minefy.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, cat));
    KeyBinding island = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.minefy.island", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, cat));
    ClientTickEvents.END_CLIENT_TICK.register(mc -> {
      p.tick();
      HardwareMonitor hw = HardwareMonitor.I; if (!hw.gpuInit) { hw.gpuInit = true; try { String r = GL11.glGetString(GL11.GL_RENDERER); if (r != null) hw.gpuName = r; } catch (Throwable ignored) {} }
      while (open.wasPressed()) if (mc.currentScreen == null && mc.player != null) mc.setScreen(new MinefyScreen(MinefyScreen.last));
      while (island.wasPressed()) if (mc.currentScreen == null && mc.player != null) mc.setScreen(new MinefyScreen(MinefyScreen.Page.NONE));
    });
    HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.of("minefy", "lyrics"), FloatingLyrics::render);
    HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.of("minefy", "island"), (ctx, tick) -> { if (MinecraftClient.getInstance().currentScreen == null) Island.render(ctx, -1, -1, false); });
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> p.stop());
    ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { p.audio.halt(); p.sp.stop(); });
  }
}
