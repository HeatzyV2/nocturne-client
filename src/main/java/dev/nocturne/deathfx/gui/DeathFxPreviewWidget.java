package dev.nocturne.deathfx.gui;

import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.deathfx.render.environment.RubyEnvironmentController;
import dev.nocturne.deathfx.render.prop.GunPropModel;
import dev.nocturne.deathfx.render.prop.NoirExecutionPropModel;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.style.Type;
import main.walksy.lib.core.gui.widget.ResetButton;
import main.walksy.lib.core.gui.widget.ScrollPanel.ExtendedPaint;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.Cursors.Cursor;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.render.preview.PreviewEntityBlit;
import main.walksy.lib.core.utils.ColorUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.pip.GuiSkinRenderState;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

public class DeathFxPreviewWidget extends OptionRowWidget<PreviewController> implements ExtendedPaint {
   private static final float HEADER_HEIGHT = 20.0F;
   private static final float CANVAS_HEIGHT = 136.0F;
   private static final float BOTTOM_PADDING = 6.0F;
   private static final float CORNER_RADIUS = 10.0F;
   private static final int CANVAS_BG_COLOR = -16250612;
   private final DeathAnimationsConfig config = DeathAnimationsConfig.getInstance();
   private final ResetButton replayButton;
   private float headerAlpha = 1.0F;
   private boolean dragging = false;

   public DeathFxPreviewWidget(Option<PreviewController> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int btnH = Math.round(16.0F * this.uiScale);
      int btnW = ResetButton.preferredWidth("Preview", btnH);
      this.replayButton = new ResetButton(0, 0, btnW, btnH, "Preview", () -> {
         PreviewController controller = this.option.getValue();
         if (controller != null) {
            controller.playSelectedAnimation();
         }
      }, 12);
      this.setHeight(Math.round(this.headerHeight() + this.canvasHeight() + 6.0F * this.uiScale));
   }

   private float headerHeight() {
      return 20.0F * this.uiScale;
   }

   private float canvasHeight() {
      return 136.0F * this.uiScale;
   }

   private float canvasX() {
      return this.getX() + 8.0F * this.uiScale;
   }

   private float canvasY() {
      return this.getY() + this.headerHeight();
   }

   private float canvasWidth() {
      return Math.max(20.0F, this.getWidth() - 16.0F * this.uiScale);
   }

   private boolean isOverCanvas(double mouseX, double mouseY) {
      return mouseX >= this.canvasX()
         && mouseX < this.canvasX() + this.canvasWidth()
         && mouseY >= this.canvasY()
         && mouseY < this.canvasY() + this.canvasHeight();
   }

   @Override
   public float paintBottom() {
      return this.getY() + this.getHeight();
   }

   @Override
   public void setHeaderAlpha(float alpha) {
      this.headerAlpha = Mth.clamp(alpha, 0.0F, 1.0F);
   }

   @Override
   public void setDissolveBand(float top, float height) {
   }

   @Override
   protected float labelAlpha(float alpha) {
      return alpha * this.headerAlpha;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      PreviewController controller = this.option.getValue();
      if (controller != null) {
         controller.update(dt);
         float x = this.canvasX();
         float y = this.canvasY();
         float w = this.canvasWidth();
         float h = this.canvasHeight();
         float radius = 10.0F * this.uiScale;
         DeathAnimationType selected = this.config.getSelectedAnimation();
         float elapsed = controller.getElapsedSeconds();
         int topBg = ColorUtils.withAlpha(-16250612, alpha);
         int botBg = topBg;
         if (selected == DeathAnimationType.RUBY_TREE && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeEnvelope(elapsed);
            if (env > 0.001F) {
               topBg = ColorUtils.withAlpha(RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 4000022, env), alpha);
               botBg = ColorUtils.withAlpha(RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 1704970, env), alpha);
            }
         } else if (selected == DeathAnimationType.BLACK_HOLE && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeBlackHoleEnvelope(elapsed);
            float warp = RubyEnvironmentController.computeBlackHoleDistortionEnvelope(elapsed);
            if (env > 0.001F) {
               int spaceTop = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 1444662, env);
               int spaceBot = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 328206, env);
               if (warp > 0.001F) {
                  spaceTop = RubyEnvironmentController.lerpColorPreservingAlpha(spaceTop, 4004986, warp * 0.42F);
               }

               topBg = ColorUtils.withAlpha(spaceTop, alpha);
               botBg = ColorUtils.withAlpha(spaceBot, alpha);
            }
         } else if (selected == DeathAnimationType.THUNDERSTORM && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeStormEnvelope(elapsed);
            float flash = RubyEnvironmentController.computeLightningFlashEnvelope(elapsed);
            if (env > 0.001F || flash > 0.001F) {
               int stormTop = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 1383208, env);
               int stormBot = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 658966, env);
               if (flash > 0.001F) {
                  stormTop = RubyEnvironmentController.lerpColorPreservingAlpha(stormTop, 13825279, flash * 0.85F);
                  stormBot = RubyEnvironmentController.lerpColorPreservingAlpha(stormBot, 6001848, flash * 0.58F);
               }

               topBg = ColorUtils.withAlpha(stormTop, alpha);
               botBg = ColorUtils.withAlpha(stormBot, alpha);
            }
         } else if (selected == DeathAnimationType.GUNSHOT && controller.isPlaying()) {
            float flash = GunPropModel.gunshotFlashStrength(elapsed);
            if (flash > 0.001F) {
               topBg = ColorUtils.withAlpha(RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 7215378, flash * 0.82F), alpha);
               botBg = ColorUtils.withAlpha(RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 2820360, flash * 0.72F), alpha);
            }
         } else if (selected == DeathAnimationType.REAPER && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeReaperEnvelope(elapsed);
            if (env > 0.001F) {
               int rTop = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 1707037, env);
               int rBot = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 525581, env);
               if (elapsed >= 0.56F && elapsed <= 0.85F) {
                  float slash = (float)Math.sin((elapsed - 0.56F) / 0.29F * Math.PI);
                  rTop = RubyEnvironmentController.lerpColorPreservingAlpha(rTop, 5378080, slash * 0.7F);
               }

               topBg = ColorUtils.withAlpha(rTop, alpha);
               botBg = ColorUtils.withAlpha(rBot, alpha);
            }
         } else if (selected == DeathAnimationType.EVOKER && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeEvokerEnvelope(elapsed);
            if (env > 0.001F) {
               float time = RubyEnvironmentController.getInstance().getVisualTimeSeconds();
               float flicker = Mth.clamp(0.5F + 0.5F * (float)Math.sin(time * Math.PI * 10.0), 0.0F, 1.0F);
               int eTop = RubyEnvironmentController.lerpColorPreservingAlpha(
                  -16250612, RubyEnvironmentController.lerpColorPreservingAlpha(1573672, 6164632, flicker), env
               );
               int eBot = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 918296, env);
               topBg = ColorUtils.withAlpha(eTop, alpha);
               botBg = ColorUtils.withAlpha(eBot, alpha);
            }
         } else if (selected == DeathAnimationType.LAST_CIGAR && controller.isPlaying()) {
            float smokeEnv = elapsed >= 0.95F && elapsed <= 2.45F ? (float)Math.sin((elapsed - 0.95F) / 1.5F * Math.PI) : 0.0F;
            if (smokeEnv > 0.001F) {
               topBg = ColorUtils.withAlpha(RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 1710882, smokeEnv * 0.65F), alpha);
               botBg = ColorUtils.withAlpha(RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 921106, smokeEnv * 0.65F), alpha);
            }
         } else if (selected == DeathAnimationType.NOIR_EXECUTION && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeNoirExecutionEnvelope(elapsed);
            float shot = NoirExecutionPropModel.executionShotFlashStrength(elapsed);
            if (env > 0.001F || shot > 0.001F) {
               float time = RubyEnvironmentController.getInstance().getVisualTimeSeconds();
               float flicker = Mth.clamp(0.5F + 0.5F * (float)Math.sin(time * Math.PI * 10.0), 0.0F, 1.0F);
               int mTop = RubyEnvironmentController.lerpColorPreservingAlpha(
                  -16250612, RubyEnvironmentController.lerpColorPreservingAlpha(1180421, 7997718, flicker), env
               );
               int mBot = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 655875, env);
               if (shot > 0.001F) {
                  mTop = RubyEnvironmentController.lerpColorPreservingAlpha(mTop, 12063778, shot * 0.85F);
               }

               topBg = ColorUtils.withAlpha(mTop, alpha);
               botBg = ColorUtils.withAlpha(mBot, alpha);
            }
         } else if (selected == DeathAnimationType.GRAVEYARD && controller.isPlaying()) {
            float env = RubyEnvironmentController.computeGraveyardEnvelope(elapsed);
            if (env > 0.001F) {
               float time = RubyEnvironmentController.getInstance().getVisualTimeSeconds();
               float flicker = Mth.clamp(0.5F + 0.5F * (float)Math.sin(time * Math.PI * 9.0), 0.0F, 1.0F);
               int gTop = RubyEnvironmentController.lerpColorPreservingAlpha(
                  -16250612, RubyEnvironmentController.lerpColorPreservingAlpha(264988, 1196712, flicker), env
               );
               int gBot = RubyEnvironmentController.lerpColorPreservingAlpha(-16250612, 198418, env);
               topBg = ColorUtils.withAlpha(gTop, alpha);
               botBg = ColorUtils.withAlpha(gBot, alpha);
            }
         }

         graphics.fillRoundedGradient(x, y, x + w, y + h, topBg, topBg, botBg, botBg, radius);
         int borderCol = ColorUtils.withAlpha(520093695, alpha);
         float borderPx = 1.0F / Math.max(1.0F, this.uiScale);
         graphics.fill(x + radius, y, x + w - radius, y + borderPx, borderCol, null);
         int margin = Math.round(6.0F * this.uiScale);
         int btnH = Math.round(16.0F * this.uiScale);
         String btnText = controller.isPlaying() ? "Replay" : "Preview";
         int btnW = ResetButton.preferredWidth(btnText, btnH);
         this.replayButton.setWidth(btnW);
         this.replayButton.setHeight(btnH);
         this.replayButton.setX(Math.round(x + w - margin - btnW));
         this.replayButton.setY(Math.round(y + margin));
         this.replayButton.setAlpha(alpha);
         boolean overButton = this.replayButton.isMouseOver(mouseX, mouseY);
         boolean overCanvas = !overButton && this.isOverCanvas(mouseX, mouseY) && !OptionRowWidget.coveredByOverlay(mouseX, mouseY);
         if (this.dragging || overCanvas) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         Minecraft client = Minecraft.getInstance();
         if (client != null) {
            PlayerModel model = controller.getActiveModel(client);
            Identifier skin = controller.getSkinTexture(client);
            if (model != null && skin != null) {
               float viewTop = y + 6.0F * this.uiScale;
               float viewBottom = y + h - 8.0F * this.uiScale;
               Matrix3x2f pose = new Matrix3x2f(graphics.pose());
               int x0 = Math.round(pose.m00() * (x + 2.0F) + pose.m20());
               int y0 = Math.round(pose.m11() * viewTop + pose.m21());
               int x1 = Math.round(pose.m00() * (x + w - 2.0F) + pose.m20());
               int y1 = Math.round(pose.m11() * viewBottom + pose.m21());
               if (x1 > x0 + 4 && y1 > y0 + 4) {
                  float boxW = x1 - x0;
                  float boxH = y1 - y0;
                  float zoom = previewZoom(selected, controller.isPlaying(), elapsed);
                  float scale = Math.min(boxW, boxH) * 0.25F * zoom;
                  float yPivot = -(boxH * 0.5F) / scale;
                  GuiGraphics extractor = graphics.context().extractor();
                  GuiSkinRenderState state = new GuiSkinRenderState(
                     model, skin, controller.getCameraPitch(), controller.getCameraYaw(), yPivot, x0, y0, x1, y1, scale, extractor.scissorStack.peek()
                  );
                  PreviewEntityBlit blit = new PreviewEntityBlit(x0, y0, x1, y1, alpha, graphics.scissor());
                  PreviewBlitBridge.register(state, blit);
                  graphics.submit(blit);
                  extractor.guiRenderState.submitPicturesInPictureState(state);
               }
            }
         }

         float captionSize = Type.CAPTION1.size() * this.uiScale;
         float pad = 8.0F * this.uiScale;
         float topBaselineY = y + pad + captionSize * 0.8F;
         float topTextY = Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(topBaselineY, captionSize);
         Fonts.SFPRO_DISPLAY_MEDIUM
            .extract(graphics, selected.getDisplayName(), x + pad, topTextY, captionSize, ColorUtils.withAlpha(Theme.get().secondaryLabel(), alpha));
         String hint = "Drag to rotate";
         float hintW = Fonts.SFPRO_DISPLAY.width(hint, captionSize);
         float bottomBaselineY = y + h - 7.0F * this.uiScale;
         float bottomTextY = Fonts.SFPRO_DISPLAY.topForBaseline(bottomBaselineY, captionSize);
         Fonts.SFPRO_DISPLAY.extract(graphics, hint, x + w - pad - hintW, bottomTextY, captionSize, ColorUtils.withAlpha(Theme.get().tertiaryLabel(), alpha));
         if (controller.isPlaying()) {
            float barX = x + pad;
            float barW = w - pad * 2.0F;
            float barH = 1.6F * this.uiScale;
            float barY = y + h - 4.0F * this.uiScale;
            int trackCol = ColorUtils.withAlpha(553648127, alpha);
            int fillCol = ColorUtils.withAlpha(Theme.get().accent(), alpha);
            graphics.fillRoundedGradient(barX, barY, barX + barW, barY + barH, trackCol, trackCol, trackCol, trackCol, barH * 0.5F);
            float progressW = Math.max(barH, barW * controller.getProgress());
            graphics.fillRoundedGradient(barX, barY, barX + progressW, barY + barH, fillCol, fillCol, fillCol, fillCol, barH * 0.5F);
         }

         this.replayButton.setMessage(Component.literal(btnText));
         graphics.widget(this.replayButton, mouseX, mouseY, 0.0F);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.replayButton.isMouseOver(event.x(), event.y())) {
         return this.replayButton.mouseClicked(event, doubleClick);
      } else if (event.button() == 0 && this.isOverCanvas(event.x(), event.y())) {
         this.dragging = true;
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (this.replayButton.mouseDragged(event, dragX, dragY)) {
         return true;
      }

      if (!this.dragging) {
         return false;
      }

      PreviewController controller = this.option.getValue();
      if (controller != null) {
         controller.dragRotation(dragX, dragY);
      }

      return true;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.replayButton.mouseReleased(event)) {
         this.dragging = false;
         return true;
      } else {
         boolean was = this.dragging;
         this.dragging = false;
         return was;
      }
   }

   private static float previewZoom(DeathAnimationType selected, boolean playing, float elapsedSeconds) {
      if (!playing) {
         return 1.0F;
      }

      float target = switch (selected) {
         case RUBY_TREE -> 0.42F;
         case BLACK_HOLE -> 0.68F;
         case THUNDERSTORM -> 0.78F;
         case REAPER -> 0.58F;
         case EVOKER -> 0.68F;
         case NOIR_EXECUTION -> 0.72F;
         case GRAVEYARD -> 0.54F;
         default -> 1.0F;
      };
      if (target == 1.0F) {
         return 1.0F;
      }

      float t = Mth.clamp(elapsedSeconds / 0.28F, 0.0F, 1.0F);
      float smooth = t * t * (3.0F - 2.0F * t);
      return 1.0F + (target - 1.0F) * smooth;
   }
}
