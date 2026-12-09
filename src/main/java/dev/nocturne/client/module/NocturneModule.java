package dev.nocturne.client.module;

import java.util.List;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.RowContext;
import net.minecraft.client.Minecraft;

public interface NocturneModule {
   String id();

   String name();

   String subtitle();

   NocturneModule.Category category();

   default boolean hasMasterToggle() {
      return true;
   }

   default boolean onSidebarRightClick() {
      return false;
   }

   boolean isEnabled();

   void setEnabled(boolean var1);

   default void init() {
   }

   default void onClientTick(Minecraft client) {
   }

   default void onWorldJoin(Minecraft client) {
   }

   default void onWorldDisconnect(Minecraft client) {
   }

   default void onScreenOpened() {
   }

   default void onTabDeselected() {
   }

   default void onReset() {
   }

   default void saveConfig() {
   }

   void buildSettings(ScrollPanel var1, RowContext var2, float var3, int var4, int var5, List<Option<?>> var6);

   enum Category {
      MODULES("MODULES"),
      SYSTEM("SYSTEM");

      private final String label;

      Category(String label) {
         this.label = label;
      }

      public String label() {
         return this.label;
      }
   }
}
