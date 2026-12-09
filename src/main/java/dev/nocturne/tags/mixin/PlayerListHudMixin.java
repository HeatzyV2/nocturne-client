package dev.nocturne.tags.mixin;

import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.model.TagIcon;
import dev.nocturne.tags.sync.HierarchySyncManager;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerListHudMixin {
   @Shadow
   @Final
   private static Comparator<PlayerInfo> PLAYER_COMPARATOR;
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "getPlayerInfos", at = @At("HEAD"), cancellable = true)
   private void sortHierarchyMembersFirst(CallbackInfoReturnable<List<PlayerInfo>> cir) {
      if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.connection != null) {
         if (NocturneTagsConfig.getInstance().isEnabled()) {
            HierarchySyncManager sync = HierarchySyncManager.getInstance();
            Comparator<PlayerInfo> hierarchyComparator = Comparator.<PlayerInfo>comparingInt(
                  entry -> sync.getMemberPriority(
                     entry.getProfile() != null ? entry.getProfile().id() : null,
                     entry.getProfile() != null ? entry.getProfile().name() : null,
                     entry.getTabListDisplayName()
                  )
               )
               .thenComparing(PLAYER_COMPARATOR);
            List<PlayerInfo> sorted = sync.collectTabEntriesWithOnlineHierarchy(this.minecraft).stream().sorted(hierarchyComparator).limit(80L).toList();
            cir.setReturnValue(sorted);
         }
      }
   }

   @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
   private void prependMoonIconInTab(PlayerInfo entry, CallbackInfoReturnable<Component> cir) {
      if (NocturneTagsConfig.getInstance().isEnabled() && entry != null) {
         Component original = (Component)cir.getReturnValue();
         if (original != null) {
            HierarchySyncManager sync = HierarchySyncManager.getInstance();
            UUID uuid = entry.getProfile() != null ? entry.getProfile().id() : null;
            String name = entry.getProfile() != null ? entry.getProfile().name() : null;
            CustomTag factionTag = sync.getFactionTagForTab(uuid, name, original);
            if (factionTag != null) {
               String raw = original.getString();
               String glyph = factionTag.getIcon().hasIcon() ? factionTag.getIcon().getGlyph() : TagIcon.MOON.getGlyph();
               if (raw.indexOf(glyph) == -1) {
                  MutableComponent iconPrefix = Component.literal(glyph + " ").setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE));
                  cir.setReturnValue(Component.empty().append(iconPrefix).append(original));
               }
            }
         }
      }
   }
}
