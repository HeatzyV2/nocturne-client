package dev.nocturne.client.hud.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

public final class Mc {
   private Mc() {
   }

   public static Gui hud() {
      return Minecraft.getInstance().gui;
   }
}
