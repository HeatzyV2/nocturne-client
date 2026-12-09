package dev.nocturne.deathfx.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.deathfx.gui.DeathAnimationsScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.input.KeyEvent;

public final class KeybindManager {
   private static KeyMapping openMenuKeyBinding;

   private KeybindManager() {
   }

   public static void register() {
      DeathAnimationsConfig config = DeathAnimationsConfig.getInstance();
      openMenuKeyBinding = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.nocturne_fx.open_menu", Type.KEYSYM, config.getMenuKeyCode(), Category.MISC)
      );
   }

   public static void tick(Minecraft client) {
      if (openMenuKeyBinding != null && client != null) {
         syncConfigFromMinecraftKeybind();

         while (openMenuKeyBinding.consumeClick()) {
            if (client.getOverlay() == null) {
               if (client.screen == null) {
                  client.setScreen(new DeathAnimationsScreen());
               } else if (client.screen instanceof DeathAnimationsScreen screen) {
                  screen.onClose();
               }
            }
         }
      }
   }

   public static void setMenuKeyCode(int glfwKeyCode) {
      if (glfwKeyCode > 0 && glfwKeyCode != 256) {
         DeathAnimationsConfig.getInstance().setMenuKeyCode(glfwKeyCode);
         if (openMenuKeyBinding != null) {
            openMenuKeyBinding.setKey(Type.KEYSYM.getOrCreate(glfwKeyCode));
            KeyMapping.resetMapping();
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.options != null) {
               client.options.save();
            }
         }
      }
   }

   public static String getBoundKeyLabel() {
      if (openMenuKeyBinding != null) {
         return openMenuKeyBinding.getTranslatedKeyMessage().getString();
      }

      int code = DeathAnimationsConfig.getInstance().getMenuKeyCode();
      return Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
   }

   public static boolean matchesKey(KeyEvent input) {
      return openMenuKeyBinding != null && !openMenuKeyBinding.isUnbound() && openMenuKeyBinding.matches(input);
   }

   private static void syncConfigFromMinecraftKeybind() {
      if (!openMenuKeyBinding.isUnbound()) {
         Key bound = InputConstants.getKey(openMenuKeyBinding.saveString());
         if (bound.getType() == Type.KEYSYM) {
            int code = bound.getValue();
            if (code > 0 && code != DeathAnimationsConfig.getInstance().getMenuKeyCode()) {
               DeathAnimationsConfig.getInstance().setMenuKeyCode(code);
            }
         }
      }
   }
}
