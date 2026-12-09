package dev.nocturne.client.gui;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.hud.OverlayElement;
import dev.nocturne.client.hud.OverlayManager;
import dev.nocturne.client.hud.compat.HudConfig;
import dev.nocturne.client.spotify.SpotifyHudRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.utils.ColorUtils;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

/**
 * HUD layout editing straight from the chat: open the chat, then drag any HUD element (or the Spotify card) to
 * move it, drag its bottom-right corner or scroll over it to resize it, right-click it to reset it.
 * The card's transport buttons stay clickable while the chat is open.
 */
public final class ChatHudEditor {
   private static final float SNAP_MARGIN = 6.0F;
   private static final float SNAP_THRESHOLD = 5.0F;
   private static final float HANDLE = 6.0F;
   private static boolean initialized;
   private static boolean dragging;
   private static boolean resizing;
   private static double startMouseX;
   private static double startMouseY;
   private static float startX;
   private static float startY;
   private static float startW;
   private static float startScale;
   private static boolean snapX;
   private static boolean snapY;
   private static float hoverAnim;

   private ChatHudEditor() {
   }

   public static void init() {
      if (initialized) {
         return;
      }

      initialized = true;
      ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
         if (screen instanceof ChatScreen) {
            dragging = false;
            resizing = false;
            activeId = null;
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !mouseClicked(click));
            ScreenMouseEvents.allowMouseDrag(screen).register((s, click, dx, dy) -> !mouseDragged(click));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> !mouseReleased());
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, h, v) -> !mouseScrolled(mx, my, v));
         }
      });
   }

   public static boolean isEditing() {
      return Minecraft.getInstance().screen instanceof ChatScreen;
   }

   public static final float SPOTIFY_MIN_SCALE = 0.4F;
   public static final float SPOTIFY_MAX_SCALE = 1.5F;
   private static String activeId;
   private static String hoveredId;

   /** Something on the HUD that can be moved and resized from the chat. */
   private interface Target {
      String id();

      String label();

      float x();

      float y();

      float w();

      float h();

      float scale();

      float minScale();

      float maxScale();

      void moveTo(float x, float y, float screenW, float screenH);

      /** Applies a new scale; returns the size it now has, measured without waiting for the next frame. */
      float[] rescale(float scale, float screenW, float screenH);

      void reset();

      default boolean contains(double mx, double my) {
         return mx >= this.x() && mx <= this.x() + this.w() && my >= this.y() && my <= this.y() + this.h();
      }
   }

   private static final class SpotifyTarget implements Target {
      private final SpotifyHudRenderer.HudBounds b;

      SpotifyTarget(SpotifyHudRenderer.HudBounds b) {
         this.b = b;
      }

      public String id() {
         return "spotify";
      }

      public String label() {
         return "Spotify";
      }

      public float x() {
         return this.b.x();
      }

      public float y() {
         return this.b.y();
      }

      public float w() {
         return this.b.w();
      }

      public float h() {
         return this.b.h();
      }

      public float scale() {
         return NocturneClientConfig.getInstance().getSpotifyHudScale();
      }

      public float minScale() {
         return SPOTIFY_MIN_SCALE;
      }

      public float maxScale() {
         return SPOTIFY_MAX_SCALE;
      }

      public void moveTo(float x, float y, float screenW, float screenH) {
         float maxX = Math.max(1.0F, screenW - this.w());
         float maxY = Math.max(1.0F, screenH - this.h());
         NocturneClientConfig.getInstance().setSpotifyHudCustomPos(Mth.clamp(x / maxX, 0.0F, 1.0F), Mth.clamp(y / maxY, 0.0F, 1.0F));
      }

      public float[] rescale(float scale, float screenW, float screenH) {
         NocturneClientConfig.getInstance().setSpotifyHudScale(scale);
         SpotifyHudRenderer.HudBounds nb = SpotifyHudRenderer.computeBounds(Math.round(screenW), Math.round(screenH));
         return new float[]{nb.w(), nb.h()};
      }

      public void reset() {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         cfg.resetHudPositions();
         cfg.setSpotifyHudScale(1.0F);
      }
   }

   private record ElementTarget(OverlayElement element, int[] b) implements Target {
      public String id() {
         return this.element.id;
      }

      public String label() {
         return this.element.label;
      }

      public float x() {
         return this.b[0];
      }

      public float y() {
         return this.b[1];
      }

      public float w() {
         return this.b[2];
      }

      public float h() {
         return this.b[3];
      }

      public float scale() {
         return OverlayManager.scale(this.element.id);
      }

      public float minScale() {
         return OverlayManager.SCALE_MIN;
      }

      public float maxScale() {
         return OverlayManager.SCALE_MAX;
      }

      public void moveTo(float x, float y, float screenW, float screenH) {
         int sw = Math.round(screenW);
         int sh = Math.round(screenH);
         OverlayManager.setTopLeft(this.element.id, Math.round(x), Math.round(y), this.b[2], this.b[3], sw, sh);
         OverlayManager.autoAnchor(this.element.id, this.b[2], this.b[3], sw, sh);
         this.b[0] = Math.round(x);
         this.b[1] = Math.round(y);
      }

      public float[] rescale(float scale, float screenW, float screenH) {
         float old = Math.max(0.01F, OverlayManager.scale(this.element.id));
         OverlayManager.setScale(this.element.id, scale);
         float ratio = OverlayManager.scale(this.element.id) / old;
         this.b[2] = Math.max(1, Math.round(this.b[2] * ratio));
         this.b[3] = Math.max(1, Math.round(this.b[3] * ratio));
         return new float[]{this.b[2], this.b[3]};
      }

      public void reset() {
         OverlayManager.reset(this.element.id);
      }
   }

   /** Every editable box, bottom-most first. */
   private static List<Target> targets() {
      List<Target> out = new ArrayList<>();
      for (Map.Entry<String, int[]> e : OverlayManager.lastBounds().entrySet()) {
         OverlayElement el = OverlayManager.byId(e.getKey());
         if (el != null) {
            out.add(new ElementTarget(el, e.getValue().clone()));
         }
      }

      if (spotifyEditable()) {
         Minecraft mc = Minecraft.getInstance();
         out.add(new SpotifyTarget(SpotifyHudRenderer.computeBounds(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight())));
      }

      return out;
   }

   private static Target find(String id) {
      if (id != null) {
         for (Target t : targets()) {
            if (t.id().equals(id)) {
               return t;
            }
         }
      }
      return null;
   }

   private static Target topAt(double mx, double my) {
      List<Target> all = targets();
      for (int i = all.size() - 1; i >= 0; i--) {
         Target t = all.get(i);
         if (t.contains(mx, my) || overHandle(t, mx, my)) {
            return t;
         }
      }
      return null;
   }

   private static boolean spotifyEditable() {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      return isEditing() && cfg.isSpotifyHudEnabled() && cfg.isSpotifyShowHudCard() && SpotifyHudRenderer.isShowing();
   }

   private static boolean overHandle(Target b, double mx, double my) {
      return mx >= b.x() + b.w() - HANDLE - 1.0F && mx <= b.x() + b.w() + 2.0F && my >= b.y() + b.h() - HANDLE - 1.0F && my <= b.y() + b.h() + 2.0F;
   }

   private static void persist() {
      OverlayManager.save();
      HudConfig.get().save();
      NocturneClientConfig.getInstance().save();
   }

   private static boolean mouseClicked(MouseButtonEvent click) {
      if (!isEditing()) {
         return false;
      }

      if (click.button() == 0 && spotifyEditable()) {
         int button = SpotifyHudRenderer.buttonAt(click.x(), click.y());
         if (button >= 0) {
            SpotifyHudRenderer.pressButton(button);
            return true;
         }
      }

      Target b = topAt(click.x(), click.y());
      if (b == null) {
         return false;
      }

      if (click.button() == 1) {
         b.reset();
         persist();
         return true;
      }

      if (click.button() != 0) {
         return false;
      }

      dragging = true;
      activeId = b.id();
      resizing = overHandle(b, click.x(), click.y());
      startMouseX = click.x();
      startMouseY = click.y();
      startX = b.x();
      startY = b.y();
      startW = b.w();
      startScale = b.scale();
      return true;
   }

   private static boolean mouseDragged(MouseButtonEvent click) {
      if (!dragging) {
         return false;
      }

      Target b = find(activeId);
      if (b == null) {
         return true;
      }

      Minecraft mc = Minecraft.getInstance();
      float screenW = mc.getWindow().getGuiScaledWidth();
      float screenH = mc.getWindow().getGuiScaledHeight();
      double dx = click.x() - startMouseX;
      double dy = click.y() - startMouseY;
      if (resizing) {
         float ratio = (float)((startW + dx) / Math.max(1.0F, startW));
         b.rescale(Mth.clamp(startScale * ratio, b.minScale(), b.maxScale()), screenW, screenH);
         return true;
      }

      float bw = b.w();
      float bh = b.h();
      float maxX = Math.max(1.0F, screenW - bw);
      float maxY = Math.max(1.0F, screenH - bh);
      float nx = Mth.clamp((float)(startX + dx), 0.0F, maxX);
      float ny = Mth.clamp((float)(startY + dy), 0.0F, maxY);
      snapX = false;
      snapY = false;
      float cx = (screenW - bw) * 0.5F;
      float cy = (screenH - bh) * 0.5F;
      if (Math.abs(nx - cx) <= SNAP_THRESHOLD) {
         nx = cx;
         snapX = true;
      } else if (Math.abs(nx - SNAP_MARGIN) <= SNAP_THRESHOLD) {
         nx = SNAP_MARGIN;
      } else if (Math.abs(nx - (maxX - SNAP_MARGIN)) <= SNAP_THRESHOLD) {
         nx = maxX - SNAP_MARGIN;
      }

      if (Math.abs(ny - cy) <= SNAP_THRESHOLD) {
         ny = cy;
         snapY = true;
      } else if (Math.abs(ny - SNAP_MARGIN) <= SNAP_THRESHOLD) {
         ny = SNAP_MARGIN;
      } else if (Math.abs(ny - (maxY - SNAP_MARGIN)) <= SNAP_THRESHOLD) {
         ny = maxY - SNAP_MARGIN;
      }

      b.moveTo(nx, ny, screenW, screenH);
      return true;
   }

   private static boolean mouseReleased() {
      if (!dragging) {
         return false;
      }

      dragging = false;
      resizing = false;
      snapX = false;
      snapY = false;
      activeId = null;
      persist();
      return true;
   }

   private static boolean mouseScrolled(double mx, double my, double amount) {
      if (!isEditing() || amount == 0.0) {
         return false;
      }

      Target before = topAt(mx, my);
      if (before == null) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      float screenW = mc.getWindow().getGuiScaledWidth();
      float screenH = mc.getWindow().getGuiScaledHeight();
      float x = before.x();
      float y = before.y();
      float w = before.w();
      float h = before.h();
      float scale = Mth.clamp(before.scale() + (amount > 0.0 ? 0.05F : -0.05F), before.minScale(), before.maxScale());
      float[] size = before.rescale(scale, screenW, screenH);
      before.moveTo(x + (w - size[0]) * 0.5F, y + (h - size[1]) * 0.5F, screenW, screenH);
      persist();
      return true;
   }

   /** Outlines, resize handles, snap guides and a label, drawn in the HUD pass while the chat is open. */
   public static void renderOverlay(WLGraphics2D graphics) {
      if (!isEditing()) {
         hoverAnim = 0.0F;
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      int accent = cfg.getAccent().getArgb();
      float screenW = mc.getWindow().getGuiScaledWidth();
      float screenH = mc.getWindow().getGuiScaledHeight();
      double mx = mc.mouseHandler.xpos() * screenW / Math.max(1, mc.getWindow().getScreenWidth());
      double my = mc.mouseHandler.ypos() * screenH / Math.max(1, mc.getWindow().getScreenHeight());
      Target top = dragging ? find(activeId) : topAt(mx, my);
      String focus = top == null ? null : top.id();
      if (focus != null) {
         hoveredId = focus;
      }

      hoverAnim = Mth.clamp(hoverAnim + (focus != null ? 0.2F : -0.15F), 0.0F, 1.0F);
      if (dragging && !resizing) {
         int guide = ColorUtils.withAlpha(accent, 0.6F);
         if (snapX) {
            graphics.fill(screenW * 0.5F - 0.5F, 0.0F, screenW * 0.5F + 0.5F, screenH, guide, null);
         }

         if (snapY) {
            graphics.fill(0.0F, screenH * 0.5F - 0.5F, screenW, screenH * 0.5F + 0.5F, guide, null);
         }
      }

      Target labelled = null;
      for (Target b : targets()) {
         boolean hovered = b.id().equals(focus);
         if (hovered) {
            labelled = b;
         }

         float p = 2.0F;
         float x1 = b.x() - p;
         float y1 = b.y() - p;
         float x2 = b.x() + b.w() + p;
         float y2 = b.y() + b.h() + p;
         int line = ColorUtils.withAlpha(hovered ? accent : 0xFFFFFFFF, hovered ? 0.85F : 0.3F);
         dashed(graphics, x1, y1, x2, y2, line);
         int handle = ColorUtils.withAlpha(hovered ? accent : 0xFFFFFFFF, hovered ? 1.0F : 0.45F);
         graphics.fillRoundedGradient(x2 - HANDLE, y2 - HANDLE, x2 + 1.0F, y2 + 1.0F, handle, handle, handle, handle, 1.5F);
      }

      if (labelled == null && hoveredId != null && hoverAnim > 0.01F) {
         labelled = find(hoveredId);
      }

      if (labelled != null && hoverAnim > 0.01F && Fonts.SFPRO_DISPLAY_MEDIUM != null) {
         float x1 = labelled.x() - 2.0F;
         float y1 = labelled.y() - 2.0F;
         float y2 = labelled.y() + labelled.h() + 2.0F;
         String label = labelled.label() + "  ·  " + Math.round(labelled.scale() * 100.0F) + "%";
         String hint = "Glisser : déplacer  ·  Molette / coin : taille  ·  Clic droit : réinitialiser";
         float size = 6.4F;
         float hintSize = 5.2F;
         float lw = Fonts.SFPRO_DISPLAY_MEDIUM.width(label, size);
         float hw = Fonts.SFPRO_DISPLAY.width(hint, hintSize);
         float boxW = Math.max(lw, hw) + 10.0F;
         float boxH = size + hintSize + 9.0F;
         float bx = Mth.clamp(x1, 2.0F, screenW - boxW - 2.0F);
         float by = y1 - boxH - 3.0F < 2.0F ? y2 + 3.0F : y1 - boxH - 3.0F;
         int bg = ColorUtils.withAlpha(0xFF0B0E1A, 0.88F * hoverAnim);
         graphics.fillRoundedGradient(bx, by, bx + boxW, by + boxH, bg, bg, bg, bg, 4.0F);
         int edge = ColorUtils.withAlpha(accent, 0.9F * hoverAnim);
         graphics.fill(bx + 4.0F, by, bx + boxW - 4.0F, by + 0.8F, edge, null);
         Fonts.SFPRO_DISPLAY_MEDIUM.extract(graphics, label, bx + 5.0F, by + 3.5F, size, ColorUtils.withAlpha(0xFFF1F4FF, hoverAnim));
         Fonts.SFPRO_DISPLAY.extract(graphics, hint, bx + 5.0F, by + 5.0F + size, hintSize, ColorUtils.withAlpha(0xFF9AA3BC, hoverAnim));
      }
   }

   private static void dashed(WLGraphics2D graphics, float x1, float y1, float x2, float y2, int color) {
      float dash = 4.0F;
      float gap = 3.0F;
      float t = 0.75F;

      for (float x = x1; x < x2; x += dash + gap) {
         float e = Math.min(x + dash, x2);
         graphics.fill(x, y1, e, y1 + t, color, null);
         graphics.fill(x, y2 - t, e, y2, color, null);
      }

      for (float y = y1; y < y2; y += dash + gap) {
         float e = Math.min(y + dash, y2);
         graphics.fill(x1, y, x1 + t, e, color, null);
         graphics.fill(x2 - t, y, x2, e, color, null);
      }
   }
}
