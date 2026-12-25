package dev.nocturne.client.module;

import dev.nocturne.client.module.combat.HitColorModule;
import dev.nocturne.client.module.visual.FullbrightModule;
import dev.nocturne.client.module.visual.NametagsModule;
import dev.nocturne.client.module.visual.ParticlesModule;
import dev.nocturne.client.module.visual.ZoomModule;

/**
 * Direct references used by mixins on hot paths (per frame / per entity), set once at registration so mixins
 * never search the module registry. Each hook method returns the vanilla value when its module is disabled.
 */
public final class Hooks {
	public static ZoomModule zoom;
	public static FullbrightModule fullbright;
	public static HitColorModule hitColor;
	public static NametagsModule nametags;
	public static ParticlesModule particles;
	public static dev.nocturne.client.module.visual.BlockOutlineModule blockOutline;
	public static dev.nocturne.client.module.visual.LowFireModule lowFire;
	public static dev.nocturne.client.module.visual.FoodInfoModule food;
	public static dev.nocturne.client.module.visual.CrystalPulseModule crystalPulse;
	public static dev.nocturne.client.module.visual.AnimationsModule animations;
	public static dev.nocturne.client.module.utility.BetterChatModule betterChat;
	public static dev.nocturne.client.module.visual.MapPreviewModule mapPreview;
	public static dev.nocturne.client.module.utility.TpsModule tps;
	public static dev.nocturne.client.module.visual.ShulkerPreviewModule shulker;
	public static dev.nocturne.client.module.visual.knife.CsKnivesModule knives;
	public static dev.nocturne.client.module.visual.ReflectionsModule reflections;
	public static dev.nocturne.client.module.utility.OnlineModule online;
	public static dev.nocturne.client.module.visual.NoPumpkinModule noPumpkin;
	public static dev.nocturne.client.module.visual.LowShieldModule lowShield;
	public static dev.nocturne.client.module.visual.ShortSwordsModule shortSwords;
	public static dev.nocturne.client.module.visual.NoFogModule noFog;
	public static dev.nocturne.client.module.visual.ClearWaterModule clearWater;
	public static dev.nocturne.client.module.visual.CustomTimeModule customTime;
	public static dev.nocturne.client.module.visual.TransparentGuiModule transparentGui;
	public static dev.nocturne.client.module.visual.DarkInventoryModule darkInventory;
	public static dev.nocturne.client.module.visual.CleanContainersModule cleanContainers;
	public static dev.nocturne.client.module.visual.ArmorBarModule armorBar;
	public static dev.nocturne.client.module.pvp.CrystalOptimizerModule crystalOptimizer;
	public static dev.nocturne.client.module.pvp.AnchorOptimizerModule anchorOptimizer;
	public static dev.nocturne.client.module.visual.CosmeticsModule cosmetics;
	public static dev.nocturne.client.module.visual.JumpCirclesModule jumpCircles;
	public static dev.nocturne.client.module.ported.AuraModule aura;
	public static dev.nocturne.client.module.combat.PvpRankModule pvpRank;
	public static dev.nocturne.client.module.combat.HitboxesModule hitboxes;
	public static dev.nocturne.client.module.combat.TransparentPlayersModule transparentPlayers;
	public static dev.nocturne.client.module.combat.ShieldBreakModule shieldBreak;
	public static dev.nocturne.client.module.combat.TrainingDummyModule dummy;
	public static dev.nocturne.client.module.ported.EmotesModule emotes;
	public static dev.nocturne.client.module.utility.ChatBubblesModule chatBubbles;
	public static dev.nocturne.client.module.utility.PaymentsModule payments;
	public static dev.nocturne.client.cosmos.CosmosModule cosmos;

	private Hooks() {
	}
}
