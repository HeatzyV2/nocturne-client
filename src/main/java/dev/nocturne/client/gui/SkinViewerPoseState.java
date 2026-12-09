package dev.nocturne.client.gui;

import dev.nocturne.client.emote.EmoteType;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

public final class SkinViewerPoseState {
   public static final Map<Object, SkinViewerPoseState.GuiSlot> SLOT_BY_STATE = Collections.synchronizedMap(new IdentityHashMap<>());
   public static volatile SkinViewerPoseState.GuiSlot currentCapture = null;
   public static volatile boolean renderingGuiPlayer = false;
   public static volatile EmoteType activeGuiEmote = EmoteType.NONE;
   public static volatile float armPitch = -0.78F;
   public static volatile float armYaw = 0.45F;
   public static volatile float armRoll = -0.18F;
   public static volatile long lastClickNanos = 0L;

   private SkinViewerPoseState() {
   }

   public static void beginScreenFrame() {
      SLOT_BY_STATE.clear();
      currentCapture = null;
      renderingGuiPlayer = false;
      activeGuiEmote = EmoteType.NONE;
   }

   public static void beginCapture(EmoteType type, boolean propOnly) {
      currentCapture = new SkinViewerPoseState.GuiSlot(type != null ? type : EmoteType.NONE, propOnly);
   }

   public static void endCapture() {
      currentCapture = null;
   }

   public static void updateForMenuCursor(int mouseX, int mouseY, int skinCenterX, int skinCenterY, int menuTop, int menuHeight) {
      float normY = Math.max(-1.0F, Math.min(1.0F, (mouseY - (menuTop + menuHeight * 0.5F)) / Math.max(40.0F, menuHeight * 0.5F)));
      float dx = Math.max(0.0F, Math.min(1.0F, (mouseX - skinCenterX) / 260.0F));
      armPitch = -1.28F + normY * 0.62F;
      armYaw = 0.28F + dx * 0.36F;
      armRoll = -0.35F - dx * 0.25F;
   }

   public static void triggerMenuClick() {
      lastClickNanos = System.nanoTime();
   }

   public static float clickBounce() {
      long elapsed = System.nanoTime() - lastClickNanos;
      if (elapsed >= 0L && elapsed <= 240000000L) {
         float t = (float)elapsed / 2.4E8F;
         return (float)Math.sin(t * Math.PI) * 0.35F;
      } else {
         return 0.0F;
      }
   }

   public record GuiSlot(EmoteType emote, boolean propOnly) {
   }
}
