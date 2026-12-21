package dev.nocturne.client.glint;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.NocturneClientMod;
import dev.nocturne.client.config.NocturneClientConfig;
import java.io.InputStream;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

public final class CustomGlintController {
   private static String appliedSignature = "";
   private static final Set<List<BakedQuad>> ARMOR_QUAD_LISTS = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

   private CustomGlintController() {
   }

   public static boolean isArmorItem(ItemStack stack) {
      return stack != null && !stack.isEmpty() && NocturneClientConfig.getInstance().isCustomGlintEnabled()
         ? stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR)
         : false;
   }

   public static void markArmorQuadList(List<BakedQuad> quads, boolean isArmor) {
      if (quads != null) {
         if (isArmor) {
            ARMOR_QUAD_LISTS.add(quads);
         } else {
            ARMOR_QUAD_LISTS.remove(quads);
         }
      }
   }

   public static void clearArmorQuadList(List<BakedQuad> quads) {
      if (quads != null) {
         ARMOR_QUAD_LISTS.remove(quads);
      }
   }

   public static boolean isArmorQuadList(List<BakedQuad> quads) {
      return quads != null && NocturneClientConfig.getInstance().isCustomGlintEnabled() ? ARMOR_QUAD_LISTS.contains(quads) : false;
   }

   private static String computeSignature(NocturneClientConfig cfg) {
      return !cfg.isCustomGlintEnabled()
         ? "vanilla"
         : cfg.getCustomGlintItemStyle().getId()
            + "|"
            + cfg.getCustomGlintArmorStyle().getId()
            + "|"
            + cfg.isCustomGlintTintEnabled()
            + "|"
            + cfg.getCustomGlintColor().getId()
            + "|"
            + Math.round(cfg.getCustomGlintIntensity() * 100.0F)
            + "|"
            + Math.round(cfg.getCustomGlintContrast() * 100.0F)
            + "|"
            + Math.round(cfg.getCustomGlintSaturation() * 100.0F);
   }

   public static void ensureApplied(Minecraft client) {
      if (client != null && client.getTextureManager() != null && client.getResourceManager() != null) {
         String sig = computeSignature(NocturneClientConfig.getInstance());
         if (!sig.equals(appliedSignature)) {
            applyNow(client);
         }
      }
   }

   public static void applyNow(Minecraft client) {
      if (client != null && client.getTextureManager() != null && client.getResourceManager() != null) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         boolean enabled = cfg.isCustomGlintEnabled();
         boolean tint = enabled && cfg.isCustomGlintTintEnabled();
         int tintArgb = cfg.getCustomGlintColor().getArgb();
         float intensity = enabled ? cfg.getCustomGlintIntensity() : 1.0F;
         float contrast = enabled ? cfg.getCustomGlintContrast() : 1.0F;
         float saturation = enabled ? cfg.getCustomGlintSaturation() : 1.0F;
         boolean itemCustom = enabled && !cfg.getCustomGlintItemStyle().isNone();
         boolean armorCustom = enabled && !cfg.getCustomGlintArmorStyle().isNone();
         Identifier itemSource = itemCustom ? cfg.getCustomGlintItemStyle().getTextureId() : ItemRenderer.ENCHANTED_GLINT_ITEM;
         Identifier armorSource = armorCustom ? cfg.getCustomGlintArmorStyle().getTextureId() : ItemRenderer.ENCHANTED_GLINT_ARMOR;
         swapTexture(
            client,
            ItemRenderer.ENCHANTED_GLINT_ITEM,
            itemSource,
            itemCustom && tint,
            tintArgb,
            itemCustom ? intensity : 1.0F,
            itemCustom ? contrast : 1.0F,
            itemCustom ? saturation : 1.0F
         );
         swapTexture(
            client,
            ItemRenderer.ENCHANTED_GLINT_ARMOR,
            armorSource,
            armorCustom && tint,
            tintArgb,
            armorCustom ? intensity : 1.0F,
            armorCustom ? contrast : 1.0F,
            armorCustom ? saturation : 1.0F
         );
         appliedSignature = computeSignature(cfg);
      }
   }

   public static void markDirty() {
      appliedSignature = "";
   }

   private static void swapTexture(
      Minecraft client, Identifier targetId, Identifier sourceId, boolean tint, int tintArgb, float intensity, float contrast, float saturation
   ) {
      try {
         Optional<Resource> resource = client.getResourceManager().getResource(sourceId);
         if (resource.isEmpty()) {
            return;
         }

         NativeImage image;
         try (InputStream is = resource.get().open()) {
            image = NativeImage.read(is);
         }

         if (tint
            || Math.abs(intensity - 1.0F) > 0.01F
            || Math.abs(contrast - 1.0F) > 0.01F
            || Math.abs(saturation - 1.0F) > 0.01F
            || !sourceId.equals(targetId)) {
            applyGrading(image, tint, tintArgb, intensity, contrast, saturation);
         }

         DynamicTexture tex = new DynamicTexture(targetId::toString, image);
         TextureManager tm = client.getTextureManager();

         try {
            tm.release(targetId);
         } catch (Throwable var14) {
         }

         tm.register(targetId, tex);
      } catch (Throwable t) {
         NocturneClientMod.LOGGER.warn("[Nocturne CustomGlint] Failed to swap glint texture {}: {}", targetId, t.getMessage());
      }
   }

   private static void applyGrading(NativeImage image, boolean tint, int tintArgb, float intensity, float contrast, float saturation) {
      float tr = (tintArgb >>> 16 & 0xFF) / 255.0F;
      float tg = (tintArgb >>> 8 & 0xFF) / 255.0F;
      float tb = (tintArgb & 0xFF) / 255.0F;
      int w = image.getWidth();
      int h = image.getHeight();

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int argb = image.getPixel(x, y);
            int a = argb >>> 24 & 0xFF;
            float r = (argb >>> 16 & 0xFF) / 255.0F;
            float g = (argb >>> 8 & 0xFF) / 255.0F;
            float b = (argb & 0xFF) / 255.0F;
            if (tint) {
               float lum = 0.299F * r + 0.587F * g + 0.114F * b;
               float peak = Math.max(r, Math.max(g, b));
               float base = lum * 0.45F + peak * 0.55F;
               r = base * tr;
               g = base * tg;
               b = base * tb;
            }

            float luma = 0.299F * r + 0.587F * g + 0.114F * b;
            r = luma + (r - luma) * saturation;
            g = luma + (g - luma) * saturation;
            b = luma + (b - luma) * saturation;
            float gamma = 0.72F * contrast;
            r = (float)Math.pow(Math.max(0.0F, r), gamma) * intensity;
            g = (float)Math.pow(Math.max(0.0F, g), gamma) * intensity;
            b = (float)Math.pow(Math.max(0.0F, b), gamma) * intensity;
            int outR = Math.max(0, Math.min(255, Math.round(r * 255.0F)));
            int outG = Math.max(0, Math.min(255, Math.round(g * 255.0F)));
            int outB = Math.max(0, Math.min(255, Math.round(b * 255.0F)));
            image.setPixel(x, y, a << 24 | outR << 16 | outG << 8 | outB);
         }
      }
   }
}
