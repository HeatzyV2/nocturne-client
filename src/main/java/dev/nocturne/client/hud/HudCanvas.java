package dev.nocturne.client.hud;

import java.util.UUID;
import main.walksy.lib.core.render.WLGraphics2D;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.Optional;

/** {@link Canvas} drawn through WalksyLib, so the HUD shares the client's rounded shapes and render order. */
public final class HudCanvas implements Canvas {
   private static final Identifier STEVE = Identifier.withDefaultNamespace("textures/entity/player/wide/steve.png");
   private final WLGraphics2D g;
   private final Minecraft mc = Minecraft.getInstance();
   private int scissorDepth;

   public HudCanvas(WLGraphics2D g) {
      this.g = g;
   }

   public WLGraphics2D graphics() {
      return this.g;
   }

   @Override
   public void fill(int x, int y, int x2, int y2, int argb) {
      if ((argb >>> 24) != 0) {
         this.g.fill(x, y, x2, y2, argb, null);
      }
   }

   @Override
   public void gradientV(int x, int y, int w, int h, int top, int bottom) {
      this.g.fillRoundedGradient(x, y, x + w, y + h, top, top, bottom, bottom, 0.0F);
   }

   @Override
   public void roundRect(int x, int y, int w, int h, float radius, int argb) {
      if (w > 0 && h > 0 && (argb >>> 24) != 0) {
         float r = Math.min(radius, Math.min(w, h) / 2.0F);
         this.g.fillRoundedGradient(x, y, x + w, y + h, argb, argb, argb, argb, r);
      }
   }

   @Override
   public void card(int x, int y, int w, int h, int bg, int border, int thickness, float radius) {
      if (thickness > 0 && (border >>> 24) != 0) {
         this.roundRect(x, y, w, h, radius, border);
         this.roundRect(x + thickness, y + thickness, w - 2 * thickness, h - 2 * thickness, Math.max(0.0F, radius - thickness), bg);
      } else {
         this.roundRect(x, y, w, h, radius, bg);
      }
   }

   @Override
   public void text(String s, int x, int y, int argb, boolean shadow) {
      if (s != null && !s.isEmpty()) {
         this.g.text(this.mc.font, s, x, y, argb, shadow);
      }
   }

   @Override
   public void centeredText(String s, int cx, int y, int argb, boolean shadow) {
      this.text(s, cx - this.textWidth(s) / 2, y, argb, shadow);
   }

   @Override
   public int textWidth(String s) {
      return s == null ? 0 : this.mc.font.width(s);
   }

   @Override
   public int lineHeight() {
      return 9;
   }

   @Override
   public boolean richText(Object handle, int x, int y, int argb, boolean shadow) {
      if (handle instanceof Component comp) {
         this.text(legacy(comp), x, y, argb, shadow);
         return true;
      }
      return false;
   }

   @Override
   public int richWidth(Object handle) {
      return handle instanceof Component comp ? this.mc.font.width(comp) : -1;
   }

   /** The component as a string with section-sign colour codes, which the string text path still understands. */
   private static String legacy(Component comp) {
      StringBuilder sb = new StringBuilder();
      comp.visit((Style style, String part) -> {
         if (!part.isEmpty()) {
            sb.append("§r");
            TextColor color = style.getColor();
            if (color != null) {
               sb.append('§').append(nearest(color.getValue()).getChar());
            }
            if (style.isBold()) {
               sb.append("§l");
            }
            if (style.isItalic()) {
               sb.append("§o");
            }
            sb.append(part);
         }
         return Optional.empty();
      }, Style.EMPTY);
      return sb.toString();
   }

   private static ChatFormatting nearest(int rgb) {
      ChatFormatting best = ChatFormatting.WHITE;
      long bestD = Long.MAX_VALUE;
      for (ChatFormatting f : ChatFormatting.values()) {
         Integer c = f.getColor();
         if (c != null) {
            int dr = (c >> 16 & 255) - (rgb >> 16 & 255);
            int dg = (c >> 8 & 255) - (rgb >> 8 & 255);
            int db = (c & 255) - (rgb & 255);
            long d = (long)dr * dr + (long)dg * dg + (long)db * db;
            if (d < bestD) {
               bestD = d;
               best = f;
            }
         }
      }
      return best;
   }

   @Override
   public boolean itemStack(Object handle, int x, int y) {
      if (handle instanceof ItemStack st && !st.isEmpty()) {
         this.g.item(st, x, y);
         return true;
      }
      return false;
   }

   @Override
   public void pushScissor(int x, int y, int w, int h) {
      this.scissorDepth++;
      this.g.enableScissor(x, y, x + w, y + h);
   }

   @Override
   public void popScissor() {
      if (this.scissorDepth > 0) {
         this.scissorDepth--;
         this.g.disableScissor();
      }
   }

   @Override
   public void pushTranslate(int dx, int dy) {
      this.g.pose().pushMatrix();
      this.g.pose().translate(dx, dy);
   }

   @Override
   public void popTranslate() {
      this.g.pose().popMatrix();
   }

   @Override
   public void pushScale(int ox, int oy, float scale) {
      this.g.pose().pushMatrix();
      this.g.pose().translate(ox, oy);
      this.g.pose().scale(scale, scale);
   }

   @Override
   public void popScale() {
      this.g.pose().popMatrix();
   }

   @Override
   public void vanillaButton(int x, int y, int w, int h, boolean hovered) {
      this.card(x, y, w, h, hovered ? 0xCC1A2238 : 0xAA0F1424, 0x30FFFFFF, 1, 4.0F);
   }

   @Override
   public void textureRegion(Object handle, int x, int y, int w, int h, int u, int v, int regionW, int regionH, int texW, int texH) {
      if (handle instanceof Identifier id) {
         this.g.blit(id, x, y, u, v, w, h, regionW, regionH, texW, texH, -1);
      }
   }

   @Override
   public void playerHead(String uuid, int x, int y, int size) {
      Identifier tex = STEVE;
      try {
         if (this.mc.getConnection() != null && uuid != null) {
            PlayerInfo info = this.mc.getConnection().getPlayerInfo(UUID.fromString(uuid));
            if (info != null) {
               tex = info.getSkin().body().texturePath();
            }
         }
      } catch (RuntimeException ignored) {
      }

      this.g.blit(tex, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64, -1);
      this.g.blit(tex, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 64, -1);
   }
}
