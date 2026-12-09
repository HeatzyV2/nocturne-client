package dev.nocturne.tags.model;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public class CustomTag {
   public static final int DEFAULT_MEDIA_COLOR = 16515236;
   private String id;
   private String name;
   private int color = 16777215;
   private TagIcon icon = TagIcon.NONE;
   private boolean enabled = true;

   public CustomTag() {
      this(UUID.randomUUID().toString(), "TAG", 16777215, TagIcon.NONE, true);
   }

   public CustomTag(String id, String name, int color, TagIcon icon, boolean enabled) {
      this.id = id != null ? id : UUID.randomUUID().toString();
      this.name = name != null ? name : "";
      this.color = color;
      this.icon = icon != null ? icon : TagIcon.NONE;
      this.enabled = enabled;
   }

   public static CustomTag createMediaTag() {
      return new CustomTag("tag_media", "MEDIA", 16515236, TagIcon.CAMERA, true);
   }

   public static CustomTag createCustomTag(String name, int color, TagIcon icon) {
      return new CustomTag(UUID.randomUUID().toString(), name, color, icon, true);
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name != null ? name.trim() : "";
   }

   public boolean hasText() {
      return this.name != null && !this.name.trim().isEmpty();
   }

   public boolean isIconOnly() {
      return this.icon != null && this.icon.hasIcon() && !this.hasText();
   }

   public int getColor() {
      return this.color;
   }

   public void setColor(int color) {
      this.color = color & 16777215;
   }

   public TagIcon getIcon() {
      return this.icon != null ? this.icon : TagIcon.NONE;
   }

   public void setIcon(TagIcon icon) {
      this.icon = icon != null ? icon : TagIcon.NONE;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   public MutableComponent toFormattedText(String bracketPrefix, String bracketSuffix) {
      MutableComponent root = Component.empty();
      boolean hasName = this.hasText();
      boolean hasIcon = this.icon != null && this.icon.hasIcon();
      if (hasIcon) {
         if (!hasName) {
            root.append(Component.literal(this.icon.getGlyph()).setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)));
            return root;
         }

         root.append(Component.literal(this.icon.getGlyph() + " ").setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)));
      }

      if (hasName) {
         String prefix = bracketPrefix != null ? bracketPrefix : "[";
         String suffix = bracketSuffix != null ? bracketSuffix : "]";
         String tagString = prefix + this.name.trim() + suffix;
         MutableComponent tagText = Component.literal(tagString).setStyle(Style.EMPTY.withColor(this.color));
         root.append(tagText);
      }

      return root;
   }
}
