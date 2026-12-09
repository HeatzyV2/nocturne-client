package dev.nocturne.client.module.impl;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.nocturne.tags.NocturneTagsMod;
import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.sync.HierarchySyncManager;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.discord.DiscordPresenceManager;
import dev.nocturne.client.freelook.FreelookController;
import dev.nocturne.client.glint.CustomGlintController;
import dev.nocturne.client.gui.widget.AssetBubbleGridWidget;
import dev.nocturne.client.module.NocturneModule;
import dev.nocturne.client.motionblur.NaturalMotionBlurController;
import dev.nocturne.client.zoom.ZoomController;
import java.util.List;
import java.util.Locale;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.api.config.option.builder.SimpleOptionBuilder;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.OptionGroupHeaderWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class AssetsModule implements NocturneModule {
   private static final Identifier ICON_TAGS = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_tags.png");
   private static final Identifier ICON_WINE = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_wine.png");
   private static final Identifier ICON_GLINT = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_glint.png");
   private static final Identifier ICON_SWING = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_swing.png");
   private static final Identifier ICON_FREELOOK = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_freelook.png");
   private static final Identifier ICON_BLUR = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_blur.png");
   private static final Identifier ICON_OUTLINE = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_outline.png");
   private static final Identifier ICON_DISCORD = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_discord.png");
   private static final Identifier ICON_VIEWMODEL = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_viewmodel.png");
   private static final Identifier ICON_FOV = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_fov.png");
   private static final Identifier ICON_SATURATION = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_saturation.png");
   private static final Identifier ICON_ZOOM = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/icon_zoom.png");
   private static final int[] FREELOOK_KEYS = new int[]{342, 86, 67, 71, 88};
   private final NocturneClientConfig clientConfig = NocturneClientConfig.getInstance();
   private final NocturneTagsConfig tagsConfig = NocturneTagsConfig.getInstance();

   @Override
   public String id() {
      return "assets";
   }

   @Override
   public String name() {
      return "Assets";
   }

   @Override
   public String subtitle() {
      return "Click a bubble to toggle • Right-click to customize options";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean hasMasterToggle() {
      return false;
   }

   @Override
   public boolean isEnabled() {
      return this.tagsConfig.isEnabled()
         || this.tagsConfig.isCapesEnabled()
         || this.clientConfig.isWineGlassEnabled()
         || this.clientConfig.isCustomGlintEnabled()
         || this.clientConfig.isSwingSpeedEnabled()
         || this.clientConfig.isFreelookEnabled()
         || this.clientConfig.isMotionBlurEnabled()
         || this.clientConfig.isViewmodelEnabled()
         || this.clientConfig.isCustomFovEnabled()
         || this.clientConfig.isSaturationEnabled()
         || this.clientConfig.isDiscordPresenceEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
   }

   @Override
   public void init() {
      NocturneTagsConfig.getInstance();
      HierarchySyncManager.getInstance();
      DiscordPresenceManager.getInstance().start();
      ClientCommandRegistrationCallback.EVENT
         .register(
            (dispatcher, registryAccess) -> {
               LiteralArgumentBuilder<FabricClientCommandSource> tagsNode = (LiteralArgumentBuilder<FabricClientCommandSource>)ClientCommandManager.literal(
                     "tags"
                  )
                  .executes(ctx -> {
                     CustomTag factionTag = HierarchySyncManager.getInstance().getLocalFactionTag();
                     if (factionTag != null) {
                        NocturneTagsMod.sendClientMessage("§aVotre grade est actif : §e" + factionTag.getName() + " §7(synchronisé automatiquement).");
                     } else {
                        NocturneTagsMod.sendClientMessage("§cVous n'êtes pas répertorié dans la hiérarchie Nocturne.");
                     }

                     return 1;
                  });
               LiteralCommandNode<FabricClientCommandSource> registeredTagsNode = dispatcher.register(tagsNode);
               dispatcher.register((LiteralArgumentBuilder)ClientCommandManager.literal("nocturne_tags").redirect(registeredTagsNode));
            }
         );
   }

   @Override
   public void onClientTick(Minecraft client) {
      HierarchySyncManager.getInstance().tickOnlineMemberProbe(client);
      CustomGlintController.ensureApplied(client);
      FreelookController.getInstance().tick(client);
      ZoomController.getInstance().tick(client);
   }

   @Override
   public void onWorldJoin(Minecraft client) {
      HierarchySyncManager.getInstance().resetOnlineTracking();
      HierarchySyncManager.getInstance().fetchLatestFromRemote();
      CustomGlintController.markDirty();
      NaturalMotionBlurController.reset();
      DiscordPresenceManager.getInstance().requestImmediateUpdate();
   }

   @Override
   public void onWorldDisconnect(Minecraft client) {
      HierarchySyncManager.getInstance().resetOnlineTracking();
      FreelookController.getInstance().deactivate(client);
      NaturalMotionBlurController.reset();
      DiscordPresenceManager.getInstance().requestImmediateUpdate();
   }

   @Override
   public void saveConfig() {
      this.tagsConfig.save();
      this.clientConfig.save();
   }

   private int nextFreelookKey(int current) {
      for (int i = 0; i < FREELOOK_KEYS.length; i++) {
         if (FREELOOK_KEYS[i] == current) {
            return FREELOOK_KEYS[(i + 1) % FREELOOK_KEYS.length];
         }
      }

      return FREELOOK_KEYS[0];
   }

   private String freelookKeyName(int keyCode) {
      return Type.KEYSYM.getOrCreate(keyCode).getDisplayName().getString();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      List<AssetBubbleGridWidget.BubbleEntry> bubbles = List.of(
         new AssetBubbleGridWidget.BubbleEntry(
            "noir_tags", "Noir Tags", ICON_TAGS, () -> this.tagsConfig.isEnabled() || this.tagsConfig.isCapesEnabled(), () -> {
               boolean t = this.tagsConfig.isEnabled();
               boolean c = this.tagsConfig.isCapesEnabled();
               if (t && c) {
                  return "Tags & Capes";
               } else if (t) {
                  return "Tags Only";
               } else {
                  return c ? "Capes Only" : "Disabled";
               }
            }, () -> {
               boolean next = !this.tagsConfig.isEnabled() && !this.tagsConfig.isCapesEnabled();
               this.tagsConfig.setEnabled(next);
               this.tagsConfig.setCapesEnabled(next);
               this.tagsConfig.save();
            }, b -> b.toggle("Enable Noir Tags", this.tagsConfig::isEnabled, v -> {
               this.tagsConfig.setEnabled(v);
               this.tagsConfig.save();
            }).toggle("Enable Noir Capes", this.tagsConfig::isCapesEnabled, v -> {
               this.tagsConfig.setCapesEnabled(v);
               this.tagsConfig.save();
            }), this.tagsConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "wine_glass",
            "Wine Glass",
            ICON_WINE,
            this.clientConfig::isWineGlassEnabled,
            () -> this.clientConfig.isWineGlassEnabled() ? "Active" : "Disabled",
            () -> this.clientConfig.setWineGlassEnabled(!this.clientConfig.isWineGlassEnabled()),
            b -> b.toggle("Enable Wine Glass", this.clientConfig::isWineGlassEnabled, this.clientConfig::setWineGlassEnabled),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "swing_speed",
            "Swing Speed",
            ICON_SWING,
            this.clientConfig::isSwingSpeedEnabled,
            () -> this.clientConfig.isSwingSpeedEnabled() ? String.format(Locale.ROOT, "%.2fx", this.clientConfig.getSwingSpeedMultiplier()) : "Vanilla",
            () -> this.clientConfig.setSwingSpeedEnabled(!this.clientConfig.isSwingSpeedEnabled()),
            b -> b.toggle("Enable Swing Speed", this.clientConfig::isSwingSpeedEnabled, this.clientConfig::setSwingSpeedEnabled)
               .slider(
                  "Speed Multiplier",
                  () -> this.clientConfig.getSwingSpeedMultiplier(),
                  v -> this.clientConfig.setSwingSpeedMultiplier((float)v),
                  0.08,
                  2.5,
                  0.04
               ),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "freelook",
            "Freelook",
            ICON_FREELOOK,
            this.clientConfig::isFreelookEnabled,
            () -> {
               if (!this.clientConfig.isFreelookEnabled()) {
                  return "Disabled";
               }

               String mode = this.clientConfig.isFreelookToggleMode() ? "Toggle" : "Hold";
               return mode + " • " + this.freelookKeyName(this.clientConfig.getFreelookKeyCode());
            },
            () -> this.clientConfig.setFreelookEnabled(!this.clientConfig.isFreelookEnabled()),
            b -> b.toggle("Enable Freelook", this.clientConfig::isFreelookEnabled, this.clientConfig::setFreelookEnabled)
               .cycle(
                  "Mode",
                  () -> this.clientConfig.isFreelookToggleMode() ? "Toggle" : "Hold",
                  () -> this.clientConfig.setFreelookToggleMode(!this.clientConfig.isFreelookToggleMode()),
                  null
               )
               .keybind("Freelook Key", this.clientConfig::getFreelookKeyCode, this.clientConfig::setFreelookKeyCode),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "motion_blur",
            "Motion Blur",
            ICON_BLUR,
            this.clientConfig::isMotionBlurEnabled,
            () -> this.clientConfig.isMotionBlurEnabled() ? String.format(Locale.ROOT, "%.2f", this.clientConfig.getMotionBlurStrength()) : "Off",
            () -> this.clientConfig.setMotionBlurEnabled(!this.clientConfig.isMotionBlurEnabled()),
            b -> b.toggle("Enable Motion Blur", this.clientConfig::isMotionBlurEnabled, this.clientConfig::setMotionBlurEnabled)
               .slider("Blur Strength", () -> this.clientConfig.getMotionBlurStrength(), v -> this.clientConfig.setMotionBlurStrength((float)v), 0.1, 2.0, 0.05)
               .slider(
                  "Blur Samples",
                  () -> this.clientConfig.getMotionBlurSamples(),
                  v -> this.clientConfig.setMotionBlurSamples((int)Math.round(v)),
                  4.0,
                  32.0,
                  2.0
               ),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "zoom",
            "Zoom",
            ICON_ZOOM,
            this.clientConfig::isZoomEnabled,
            () -> this.clientConfig.isZoomEnabled() ? "Hold • " + this.freelookKeyName(this.clientConfig.getZoomKeyCode()) : "Disabled",
            () -> this.clientConfig.setZoomEnabled(!this.clientConfig.isZoomEnabled()),
            b -> b.toggle("Enable Zoom", this.clientConfig::isZoomEnabled, this.clientConfig::setZoomEnabled)
               .keybind("Zoom Key (Hold)", this.clientConfig::getZoomKeyCode, this.clientConfig::setZoomKeyCode)
               .slider(
                  "Default Zoom Factor",
                  () -> this.clientConfig.getZoomDefaultFactor(),
                  v -> this.clientConfig.setZoomDefaultFactor((float)v),
                  0.08,
                  0.65,
                  0.02
               ),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "viewmodel",
            "Viewmodel",
            ICON_VIEWMODEL,
            this.clientConfig::isViewmodelEnabled,
            () -> this.clientConfig.isViewmodelEnabled() ? String.format(Locale.ROOT, "%.2fx Scale", this.clientConfig.getViewmodelScale()) : "Vanilla",
            () -> this.clientConfig.setViewmodelEnabled(!this.clientConfig.isViewmodelEnabled()),
            b -> b.toggle("Enable Viewmodel", this.clientConfig::isViewmodelEnabled, this.clientConfig::setViewmodelEnabled)
               .slider("Offset X (Left/Right)", () -> this.clientConfig.getViewmodelX(), v -> this.clientConfig.setViewmodelX((float)v), -1.0, 1.0, 0.05)
               .slider("Offset Y (Height)", () -> this.clientConfig.getViewmodelY(), v -> this.clientConfig.setViewmodelY((float)v), -1.0, 1.0, 0.05)
               .slider("Offset Z (Depth)", () -> this.clientConfig.getViewmodelZ(), v -> this.clientConfig.setViewmodelZ((float)v), -1.5, 1.5, 0.05)
               .slider("Hand Scale", () -> this.clientConfig.getViewmodelScale(), v -> this.clientConfig.setViewmodelScale((float)v), 0.25, 2.0, 0.05)
               .slider("Pitch Rotation", () -> this.clientConfig.getViewmodelPitch(), v -> this.clientConfig.setViewmodelPitch((float)v), -90.0, 90.0, 5.0)
               .slider("Yaw Rotation", () -> this.clientConfig.getViewmodelYaw(), v -> this.clientConfig.setViewmodelYaw((float)v), -90.0, 90.0, 5.0)
               .slider("Roll Rotation", () -> this.clientConfig.getViewmodelRoll(), v -> this.clientConfig.setViewmodelRoll((float)v), -90.0, 90.0, 5.0)
               .toggle("Apply to Offhand", this.clientConfig::isViewmodelAffectOffhand, this.clientConfig::setViewmodelAffectOffhand),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "custom_fov",
            "Custom FOV",
            ICON_FOV,
            this.clientConfig::isCustomFovEnabled,
            () -> this.clientConfig.isCustomFovEnabled() ? Math.round(this.clientConfig.getCustomFovValue()) + "°" : "Vanilla",
            () -> this.clientConfig.setCustomFovEnabled(!this.clientConfig.isCustomFovEnabled()),
            b -> b.toggle("Enable Custom FOV", this.clientConfig::isCustomFovEnabled, this.clientConfig::setCustomFovEnabled)
               .slider("FOV (Degrees)", () -> this.clientConfig.getCustomFovValue(), v -> this.clientConfig.setCustomFovValue((float)v), 30.0, 170.0, 1.0)
               .toggle("Disable Dynamic FOV", this.clientConfig::isCustomFovDisableDynamic, this.clientConfig::setCustomFovDisableDynamic),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry(
            "saturation",
            "Saturation",
            ICON_SATURATION,
            this.clientConfig::isSaturationEnabled,
            () -> this.clientConfig.isSaturationEnabled() ? Math.round(this.clientConfig.getSaturationLevel() * 100.0F) + "%" : "Vanilla",
            () -> this.clientConfig.setSaturationEnabled(!this.clientConfig.isSaturationEnabled()),
            b -> b.toggle("Enable Saturation", this.clientConfig::isSaturationEnabled, this.clientConfig::setSaturationEnabled)
               .slider("Saturation Level", () -> this.clientConfig.getSaturationLevel(), v -> this.clientConfig.setSaturationLevel((float)v), 0.0, 2.5, 0.05),
            this.clientConfig::save
         ),
         new AssetBubbleGridWidget.BubbleEntry("discord_presence", "Discord RPC", ICON_DISCORD, this.clientConfig::isDiscordPresenceEnabled, () -> {
            if (!this.clientConfig.isDiscordPresenceEnabled()) {
               return "Disabled";
            } else {
               return DiscordPresenceManager.getInstance().isConnected() ? "Connected" : "Waiting...";
            }
         }, () -> {
            this.clientConfig.setDiscordPresenceEnabled(!this.clientConfig.isDiscordPresenceEnabled());
            DiscordPresenceManager.getInstance().requestImmediateUpdate();
         }, b -> b.toggle("Enable Discord RPC", this.clientConfig::isDiscordPresenceEnabled, v -> {
            this.clientConfig.setDiscordPresenceEnabled(v);
            DiscordPresenceManager.getInstance().requestImmediateUpdate();
         }).toggle("Show Server / Status", this.clientConfig::isDiscordShowStatus, v -> {
            this.clientConfig.setDiscordShowStatus(v);
            DiscordPresenceManager.getInstance().requestImmediateUpdate();
         }).toggle("Show Elapsed Time", this.clientConfig::isDiscordShowElapsedTime, v -> {
            this.clientConfig.setDiscordShowElapsedTime(v);
            DiscordPresenceManager.getInstance().requestImmediateUpdate();
         }), this.clientConfig::save)
      );
      Option<Object> gridOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      gridOpt.stampSource(this.name(), false);
      OptionGroupHeaderWidget gridCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("", x, y, w, 0));
      gridCard.addRow(scrollPanel.addChild(0, gridOpt, (x, y, w) -> new AssetBubbleGridWidget(gridOpt, ctx, x, y, w, rowHeight, bubbles)));
   }
}
