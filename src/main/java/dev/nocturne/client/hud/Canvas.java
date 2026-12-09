package dev.nocturne.client.hud;

public interface Canvas {
   void fill(int x, int y, int x2, int y2, int argb);

   void gradientV(int x, int y, int w, int h, int top, int bottom);

   void roundRect(int x, int y, int w, int h, float radius, int argb);

   void card(int x, int y, int w, int h, int bg, int border, int thickness, float radius);

   void text(String s, int x, int y, int argb, boolean shadow);

   void centeredText(String s, int cx, int y, int argb, boolean shadow);

   int textWidth(String s);

   int lineHeight();

   void pushScissor(int x, int y, int w, int h);

   void popScissor();

   void pushTranslate(int dx, int dy);

   void popTranslate();

   void pushScale(int ox, int oy, float scale);

   void popScale();

   void playerHead(String uuid, int x, int y, int size);

   void vanillaButton(int x, int y, int w, int h, boolean hovered);

   default void playerModel(int x, int y, int w, int h, int mouseX, int mouseY, float delta) {
   }

   default void buttonBackground(int x, int y, int w, int h, boolean hovered) {
      this.card(x, y, w, h, hovered ? -1441125824 : -1726998496, hovered ? -1606712586 : 0, hovered ? 1 : 0, Math.max(2.0F, h * 0.5F));
   }

   default void textureRegion(Object textureHandle, int x, int y, int w, int h, int u, int v, int regionW, int regionH, int texW, int texH) {
   }

   default void icon(String name, int x, int y, int size, int argb) {
   }

   /** Part of a texture shipped with the mod (assets/nocturne/textures/gui/{texture}), scaled to w×h. */
   default void sprite(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH, int texW, int texH) {
   }

   default boolean richText(Object handle, int x, int y, int argb, boolean shadow) {
      return false;
   }

   default int richWidth(Object handle) {
      return -1;
   }

   default boolean itemStack(Object handle, int x, int y) {
      return false;
   }

   default void logo(int x, int y, int size) {
   }

   default boolean glassRect(int x, int y, int w, int h, float radius, int tintArgb, float blurPx) {
      return false;
   }

   /**
    * A one-pixel frame with nothing inside. {@link #card} cannot do it: it paints the border colour as a full
    * shape and the fill over it, so a transparent fill leaves a solid block.
    */
   default void outline(int x, int y, int w, int h, int argb) {
      if (w <= 0 || h <= 0) {
         return;
      }
      this.fill(x, y, x + w, y + 1, argb);
      this.fill(x, y + h - 1, x + w, y + h, argb);
      this.fill(x, y + 1, x + 1, y + h - 1, argb);
      this.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
   }

   /**
    * Soft drop shadow under a rounded box: {@code spread} layers of decreasing alpha, offset one pixel down.
    * Cheap enough for menus; a renderer with a blur pass may draw a real Gaussian instead.
    */
   default void shadow(int x, int y, int w, int h, float radius, int argb, int spread) {
      int alpha = argb >>> 24;
      int rgb = argb & 0xFFFFFF;
      for (int i = spread; i >= 1; i--) {
         int a = alpha * (spread - i + 1) / (spread * (spread + 1) / 2 + 1);
         if (a > 0) {
            this.roundRect(x - i, y - i + 2, w + 2 * i, h + 2 * i, radius + i, a << 24 | rgb);
         }
      }
   }

   default boolean blurBackground(int x, int y, int w, int h, int tintArgb, float blurPx) {
      return false;
   }
}
