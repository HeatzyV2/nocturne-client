package dev.nocturne.client.gui.widget;

import dev.nocturne.client.emote.EmoteManager;
import dev.nocturne.client.emote.EmoteType;
import dev.nocturne.client.gui.SkinViewerPoseState;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.widget.ScrollPanel.ExtendedPaint;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.Cursors.Cursor;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;

public final class EmotePreviewWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 2;
   private static final float TILE_H = 104.0F;
   private static final float GAP = 7.0F;
   private static final float PAD = 6.0F;
   private static final EmoteType[] EMOTES = new EmoteType[]{
      EmoteType.MOTORCYCLE, EmoteType.WHEELCHAIR, EmoteType.ELECTRIC_SCOOTER, EmoteType.CASH_THRONE, EmoteType.RUSSIAN_ROULETTE
   };
   private static final String[] SUBTITLES = new String[]{
      "80s Chopper · Drivable + Engine SFX",
      "Controllable · Bicycle Wheel SFX",
      "Controllable · UFO Glide SFX",
      "55-Bundle $100 Cash Mountain",
      "1-in-6 Revolver · Click / Bang SFX"
   };
   private static final int[] ACCENTS = new int[]{-51115, -11799809, -14094200, -11930, -3830785};
   private final EmoteManager manager = EmoteManager.getInstance();
   private final float[] hoverAnims = new float[EMOTES.length];

   public EmotePreviewWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = (EMOTES.length + 2 - 1) / 2;
      float totalH = 12.0F * this.uiScale + rows * 104.0F * this.uiScale + (rows - 1) * 7.0F * this.uiScale;
      this.setHeight(Math.round(totalH));
   }

   @Override
   public float paintBottom() {
      return this.getY() + this.getHeight();
   }

   @Override
   public void setHeaderAlpha(float alpha) {
   }

   @Override
   public void setDissolveBand(float top, float height) {
   }

   @Override
   protected float labelAlpha(float alpha) {
      return 0.0F;
   }

   private float tileW() {
      float usable = Math.max(80.0F, this.getWidth() - 12.0F * this.uiScale - 7.0F * this.uiScale);
      return usable / 2.0F;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileW();
      float th = 104.0F * s;
      float gap = 7.0F * s;
      float pad = 6.0F * s;
      float radius = 9.0F * s;
      EmoteType active = this.manager.getLocalEmote();
      Minecraft mc = Minecraft.getInstance();
      GuiGraphics dc = graphics.context() != null ? graphics.context().extractor() : null;
      double sec = System.nanoTime() * 1.0E-9;

      for (int i = 0; i < EMOTES.length; i++) {
         EmoteType type = EMOTES[i];
         int col = i % 2;
         int row = i / 2;
         float tx = this.getX() + pad + col * (tw + gap);
         float ty = this.getY() + pad + row * (th + gap);
         boolean isActive = active == type;
         boolean hovered = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= tx
            && mouseX <= tx + tw
            && mouseY >= ty
            && mouseY <= ty + th;
         if (hovered) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         this.hoverAnims[i] = MathUtils.approach(this.hoverAnims[i], hovered ? 1.0F : 0.0F, 16.0F, dt);
         int accent = ACCENTS[i];
         int border = isActive ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.12F + 0.24F * this.hoverAnims[i]) * alpha);
         graphics.fillRoundedGradient(tx - 1.0F, ty - 1.0F, tx + tw + 1.0F, ty + th + 1.0F, border, border, border, border, radius + 1.0F);
         graphics.fillRoundedGradient(
            tx,
            ty,
            tx + tw,
            ty + th,
            ColorUtils.withAlpha(-16118764, alpha),
            ColorUtils.withAlpha(-15723744, alpha),
            ColorUtils.withAlpha(accent, (0.12F + 0.1F * this.hoverAnims[i]) * alpha),
            ColorUtils.withAlpha(-16316403, alpha),
            radius
         );
         if (mc != null && mc.player != null && dc != null && alpha > 0.35F) {
            int x1 = Math.round(tx + 4.0F * s);
            int y1 = Math.round(ty + 4.0F * s);
            int x2 = Math.round(tx + tw - 4.0F * s);
            int y2 = Math.round(ty + th - 24.0F * s);
            int entSize = Math.max(18, Math.round(28.0F * s * (1.0F + 0.08F * this.hoverAnims[i])));
            float cx = (x1 + x2) * 0.5F;
            float cy = (y1 + y2) * 0.5F;
            float lookX = cx + (float)Math.sin(sec * 1.1 + i * 1.3) * 55.0F;
            float lookY = cy - 10.0F;
            SkinViewerPoseState.beginCapture(type, true);

            try {
               InventoryScreen.renderEntityInInventoryFollowsMouse(dc, x1, y1, x2, y2, entSize, 0.0625F, cx, cy, mc.player);
            } catch (Throwable var41) {
            } finally {
               SkinViewerPoseState.endCapture();
            }
         }

         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, type.getDisplayName(), tx + 8.0F * s, ty + th - 15.0F * s, 8.2F * s, ColorUtils.withAlpha(-1, alpha));
         String pillText = isActive ? "ACTIVE" : "PLAY";
         float pillW = (isActive ? 32.0F : 26.0F) * s;
         float pillH = 11.5F * s;
         float px = tx + tw - 6.0F * s - pillW;
         float py = ty + 6.0F * s;
         int pillBg = isActive ? ColorUtils.withAlpha(accent, 0.94F * alpha) : ColorUtils.withAlpha(-16118764, (0.65F + 0.25F * this.hoverAnims[i]) * alpha);
         graphics.fillRoundedGradient(px, py, px + pillW, py + pillH, pillBg, pillBg, pillBg, pillBg, pillH * 0.5F);
         float ps = 5.6F * s;
         float ptw = Fonts.SFPRO_DISPLAY_BOLD.width(pillText, ps);
         Fonts.SFPRO_DISPLAY_BOLD
            .extract(
               graphics, pillText, px + (pillW - ptw) * 0.5F, py + (pillH - ps) * 0.5F - 0.6F * s, ps, ColorUtils.withAlpha(isActive ? -16250611 : -1, alpha)
            );
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float s = this.uiScale;
         float tw = this.tileW();
         float th = 104.0F * s;
         float gap = 7.0F * s;
         float pad = 6.0F * s;

         for (int i = 0; i < EMOTES.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float tx = this.getX() + pad + col * (tw + gap);
            float ty = this.getY() + pad + row * (th + gap);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               EmoteType chosen = EMOTES[i];
               if (chosen == EmoteType.RUSSIAN_ROULETTE) {
                  this.manager.setLocalEmote(chosen);
               } else {
                  this.manager.toggleLocalEmote(chosen);
               }

               Minecraft mc = Minecraft.getInstance();
               if (mc != null && this.manager.getLocalEmote() == chosen) {
                  mc.setScreen(null);
               }

               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
