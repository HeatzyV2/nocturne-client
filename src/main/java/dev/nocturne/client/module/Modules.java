package dev.nocturne.client.module;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.module.combat.ArmorStatusModule;
import dev.nocturne.client.module.combat.AttackIndicatorModule;
import dev.nocturne.client.module.combat.ClickTracker;
import dev.nocturne.client.module.combat.ComboModule;
import dev.nocturne.client.module.combat.CpsModule;
import dev.nocturne.client.module.combat.CrosshairModule;
import dev.nocturne.client.module.combat.HitColorModule;
import dev.nocturne.client.module.combat.KeystrokesModule;
import dev.nocturne.client.module.combat.ToggleSprintModule;
import dev.nocturne.client.module.utility.ClockModule;
import dev.nocturne.client.module.utility.CoordinatesModule;
import dev.nocturne.client.module.utility.FpsModule;
import dev.nocturne.client.module.utility.PingModule;
import dev.nocturne.client.module.utility.ScreenshotsModule;
import dev.nocturne.client.module.visual.DirectionHudModule;
import dev.nocturne.client.module.visual.FullbrightModule;
import dev.nocturne.client.module.visual.NametagsModule;
import dev.nocturne.client.module.visual.ParticlesModule;
import dev.nocturne.client.module.visual.PotionHudModule;
import dev.nocturne.client.module.visual.ScoreboardModule;
import dev.nocturne.client.module.visual.TimeDisplayModule;
import dev.nocturne.client.module.visual.ZoomModule;

/** The list of built-in modules, in display order. */
public final class Modules {
	private Modules() {
	}

	public static void registerAll(ModuleManager manager) {
		ClickTracker clicks = new ClickTracker(Nocturne.get().bus());
		// Combat
		manager.register(new CpsModule(clicks));
		manager.register(new KeystrokesModule(clicks));
		manager.register(new CrosshairModule());
		Hooks.hitColor = manager.register(new HitColorModule());
		manager.register(new ToggleSprintModule());
		manager.register(new ArmorStatusModule());
		manager.register(new ComboModule());
		manager.register(new AttackIndicatorModule());
		manager.register(new dev.nocturne.client.module.combat.ItemCounterModule());
		dev.nocturne.client.module.combat.CombatTracker.install(Nocturne.get().bus());
		dev.nocturne.client.cosmos.Constellation.install(Nocturne.get().bus(), Nocturne.get().root());
		manager.register(new dev.nocturne.client.module.combat.TargetHudModule());
		manager.register(new dev.nocturne.client.module.combat.ReachDisplayModule());
		manager.register(new dev.nocturne.client.module.combat.TotemPopModule());
		manager.register(new dev.nocturne.client.module.combat.HitSoundsModule());
		Hooks.hitboxes = manager.register(new dev.nocturne.client.module.combat.HitboxesModule());
		manager.register(new dev.nocturne.client.module.combat.LowHealthModule());
		manager.register(new dev.nocturne.client.module.combat.ArmorWarningModule());
		manager.register(new dev.nocturne.client.module.combat.CombatTimerModule());
		Hooks.dummy = manager.register(new dev.nocturne.client.module.combat.TrainingDummyModule());
		manager.register(new dev.nocturne.client.module.combat.KillTitleModule());
		Hooks.shieldBreak = manager.register(new dev.nocturne.client.module.combat.ShieldBreakModule());
		Hooks.transparentPlayers = manager.register(new dev.nocturne.client.module.combat.TransparentPlayersModule());
		Hooks.pvpRank = manager.register(new dev.nocturne.client.module.combat.PvpRankModule());
		// Visual
		Hooks.fullbright = manager.register(new FullbrightModule());
		Hooks.zoom = manager.register(new ZoomModule());
		Hooks.nametags = manager.register(new NametagsModule());
		manager.register(new PotionHudModule());
		manager.register(new dev.nocturne.client.module.visual.BlockInfoModule());
		manager.register(new DirectionHudModule());
		manager.register(new ScoreboardModule());
		Hooks.particles = manager.register(new ParticlesModule());
		Hooks.blockOutline = manager.register(new dev.nocturne.client.module.visual.BlockOutlineModule());
		Hooks.lowFire = manager.register(new dev.nocturne.client.module.visual.LowFireModule());
		manager.register(new TimeDisplayModule());
		Hooks.jumpCircles = manager.register(new dev.nocturne.client.module.visual.JumpCirclesModule());
		manager.register(new dev.nocturne.client.module.visual.TrailsModule());
		manager.register(new dev.nocturne.client.module.visual.FirefliesModule());
		Hooks.cosmetics = manager.register(new dev.nocturne.client.module.visual.CosmeticsModule());
		dev.nocturne.client.cosmetic.CosmeticLayer.register();
		dev.nocturne.client.cosmetic.Pets.register();
		manager.register(new dev.nocturne.client.module.visual.AuroraModule());
		Hooks.food = manager.register(new dev.nocturne.client.module.visual.FoodInfoModule());
		manager.register(new dev.nocturne.client.module.visual.HitParticlesModule());
		Hooks.crystalPulse = manager.register(new dev.nocturne.client.module.visual.CrystalPulseModule());
		Hooks.animations = manager.register(new dev.nocturne.client.module.visual.AnimationsModule());
		Hooks.mapPreview = manager.register(new dev.nocturne.client.module.visual.MapPreviewModule());
		Hooks.shulker = manager.register(new dev.nocturne.client.module.visual.ShulkerPreviewModule());
		Hooks.reflections = manager.register(new dev.nocturne.client.module.visual.ReflectionsModule());
		Hooks.knives = manager.register(new dev.nocturne.client.module.visual.knife.CsKnivesModule());
		Hooks.noPumpkin = manager.register(new dev.nocturne.client.module.visual.NoPumpkinModule());
		Hooks.lowShield = manager.register(new dev.nocturne.client.module.visual.LowShieldModule());
		Hooks.shortSwords = manager.register(new dev.nocturne.client.module.visual.ShortSwordsModule());
		Hooks.noFog = manager.register(new dev.nocturne.client.module.visual.NoFogModule());
		Hooks.clearWater = manager.register(new dev.nocturne.client.module.visual.ClearWaterModule());
		Hooks.customTime = manager.register(new dev.nocturne.client.module.visual.CustomTimeModule());
		Hooks.transparentGui = manager.register(new dev.nocturne.client.module.visual.TransparentGuiModule());
		Hooks.darkInventory = manager.register(new dev.nocturne.client.module.visual.DarkInventoryModule());
		Hooks.cleanContainers = manager.register(new dev.nocturne.client.module.visual.CleanContainersModule());
		Hooks.armorBar = manager.register(new dev.nocturne.client.module.visual.ArmorBarModule());
		manager.register(new dev.nocturne.client.module.visual.ClearGlassModule());
		manager.register(new dev.nocturne.client.module.visual.TotemStyleModule());
		Hooks.cosmos = manager.register(new dev.nocturne.client.cosmos.CosmosModule());
		// Crystal PvP and Anchor PvP: no action is ever performed for you.
		Hooks.crystalOptimizer = manager.register(new dev.nocturne.client.module.pvp.CrystalOptimizerModule());
		dev.nocturne.client.module.pvp.CrystalOptOut.register();
		manager.register(new dev.nocturne.client.module.pvp.CrystalHudModule());
		manager.register(new dev.nocturne.client.module.pvp.CrystalCounterModule());
		manager.register(new dev.nocturne.client.module.pvp.CrystalRangeModule());
		manager.register(new dev.nocturne.client.module.pvp.ObsidianFinderModule());
		Hooks.anchorOptimizer = manager.register(new dev.nocturne.client.module.pvp.AnchorOptimizerModule());
		manager.register(new dev.nocturne.client.module.pvp.AnchorHudModule());
		manager.register(new dev.nocturne.client.module.pvp.AnchorCounterModule());
		manager.register(new dev.nocturne.client.module.pvp.GlowstoneWarningModule());
		manager.register(new dev.nocturne.client.module.pvp.AnchorVisualsModule());
		// Utility
		manager.register(new CoordinatesModule());
		manager.register(new FpsModule());
		manager.register(new PingModule());
		Hooks.tps = manager.register(new dev.nocturne.client.module.utility.TpsModule());
		manager.register(new dev.nocturne.client.module.utility.AutoUpdateModule());
		manager.register(new dev.nocturne.client.module.utility.EasyVillagerModule());
		manager.register(new dev.nocturne.client.module.utility.DurabilityModule());
		manager.register(new ClockModule());
		Hooks.online = manager.register(new dev.nocturne.client.module.utility.OnlineModule());
		manager.register(new dev.nocturne.client.module.utility.WaypointsModule());
		Hooks.chatBubbles = manager.register(new dev.nocturne.client.module.utility.ChatBubblesModule());
		Hooks.payments = manager.register(new dev.nocturne.client.module.utility.PaymentsModule());
		manager.register(new dev.nocturne.client.module.utility.MenuMusicModule());
		dev.nocturne.client.online.Blocks.registerCommand();
		Hooks.betterChat = manager.register(new dev.nocturne.client.module.utility.BetterChatModule());
		// Spotify: the Spotify HUD ported from Nocturne 1.1 (with 3D lyrics) replaces the Now Playing module.
		manager.register(new ScreenshotsModule());
		// Features ported from Nocturne Client 1.1, configured here like every other module.
		manager.register(new dev.nocturne.client.module.ported.DeathAnimationsModule());
		Hooks.aura = manager.register(new dev.nocturne.client.module.ported.AuraModule());
		Hooks.emotes = manager.register(new dev.nocturne.client.module.ported.EmotesModule());
		manager.register(new dev.nocturne.client.module.ported.CustomSkyModule());
		manager.register(new dev.nocturne.client.module.ported.CustomWeatherModule());
		manager.register(new dev.nocturne.client.module.ported.EnchantGlintModule());
		manager.register(new dev.nocturne.client.module.ported.FreelookModule());
		manager.register(new dev.nocturne.client.module.ported.MotionBlurModule());
		manager.register(new dev.nocturne.client.module.ported.ViewmodelModule());
		manager.register(new dev.nocturne.client.module.ported.CustomFovModule());
		manager.register(new dev.nocturne.client.module.ported.SaturationModule());
		manager.register(new dev.nocturne.client.module.ported.SwingSpeedModule());
		manager.register(new dev.nocturne.client.module.ported.NoirTagsModule());
		manager.register(new dev.nocturne.client.module.ported.SpotifyHudModule());
		manager.register(new dev.nocturne.client.module.ported.ModularHudModule());
		manager.register(new dev.nocturne.client.module.ported.DiscordPresenceModule());
		dev.nocturne.client.module.ported.PortedSync.install(manager);
	}
}
