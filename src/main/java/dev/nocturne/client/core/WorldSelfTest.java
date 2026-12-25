package dev.nocturne.client.core;

import dev.nocturne.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development in-world test, enabled only with {@code -Dnocturne.worldtest=true}: opens the throwaway world
 * {@code run/saves/Nocturne Test}, switches the world modules on one by one and saves real screenshots into
 * {@code screenshots/nocturne-worldtest-*.png}, then quits. Never active in a normal game.
 */
final class WorldSelfTest {
	private static final String WORLD = "Nocturne Test";
	private static final int STEP_TICKS = System.getenv("NOCTURNE_TEST_SOCIAL") != null ? 14 : System.getenv("NOCTURNE_TEST_COSMOS") != null ? 10 : 30;

	private final List<Runnable> steps = new ArrayList<>();
	private final Nocturne nocturne;
	private boolean opened;
	private int ready = -1;
	private int tick;
	private int index;
	private int burstRemaining, burstFrame, burstEvery, burstWait;
	private String burstName;

	static boolean enabled() {
		return Boolean.getBoolean("nocturne.worldtest");
	}

	WorldSelfTest(Nocturne nocturne) {
		this.nocturne = nocturne;
	}

	/** Steps are added once the world is loaded, so modules are registered and the player exists. */
	private void plan(Minecraft mc) {
		if (System.getenv("NOCTURNE_TEST_PVP") != null) {
			pvp(mc);
			steps.add(mc::stop);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_SOCIAL") != null) {
			social(mc);
			steps.add(mc::stop);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_COSMOS") != null) {
			cosmos(mc, System.getenv("NOCTURNE_TEST_COSMOS"));
			steps.add(mc::stop);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_VISUALS") != null) {
			command(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
			visuals(mc);
			steps.add(mc::stop);
			return;
		}
		command(mc, "gamemode creative");
		command(mc, "time set 6000");
		command(mc, "weather clear");
		command(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
		steps.add(() -> {
			mc.player.getInventory().setSelectedSlot(0);
			mc.player.setXRot(12f);
		});
		steps.add(() -> shot("00-vanilla-sword"));
		with("cs_knives", m -> m.setEnabled(true));
		for (String type : new String[]{"KARAMBIT", "BUTTERFLY", "M9_BAYONET", "FLIP", "HUNTSMAN", "KUKRI", "TALON", "URSUS"}) {
			with("cs_knives", m -> set(m, "knife", type));
			steps.add(() -> shot("knife-" + type.toLowerCase()));
		}
		with("cs_knives", m -> set(m, "knife", "KARAMBIT"));
		for (String size : new String[]{"0.6", "1.5", "1.0"}) {
			with("cs_knives", m -> set(m, "size", size));
			steps.add(() -> shot("knife-size-" + size));
		}
		for (String finish : new String[]{"AMETHYST_MARBLE", "BLACKOUT", "SOLAR_FADE", "DAMASCUS", "CRIMSON_WEB", "AURORA", "OBSIDIAN_GOLD", "EMBER"}) {
			with("cs_knives", m -> set(m, "skin", finish));
			steps.add(() -> shot("finish-" + finish.toLowerCase()));
		}
		with("cs_knives", m -> set(m, "skin", "FACTORY"));
		for (String type : new String[]{"KARAMBIT", "BUTTERFLY", "M9_BAYONET"}) {
			with("cs_knives", m -> set(m, "knife", type));
			steps.add(() -> {
				((dev.nocturne.client.module.visual.knife.CsKnivesModule) nocturne.modules().get("cs_knives")).inspectNow();
				burst("inspect-" + type.toLowerCase(), 9, 6);
			});
		}
		with("cs_knives", m -> m.setEnabled(false));
		steps.add(() -> {
			mc.player.setXRot(30f);
			shot("10-world-before");
		});
		with("reflections", m -> m.setEnabled(true));
		steps.add(() -> shot("10-world-reflections"));
		command(mc, "weather rain");
		steps.add(() -> {
		});
		steps.add(() -> shot("10-world-reflections-rain"));
		command(mc, "weather clear");
		with("reflections", m -> m.setEnabled(false));
		with("jump_circles", m -> m.setEnabled(true));
		steps.add(() -> {
			mc.player.setXRot(55f);
			((dev.nocturne.client.module.visual.JumpCirclesModule) nocturne.modules().get("jump_circles")).add(mc.player.position(), 1f);
			burst("jump-circle", 4, 4);
		});
		with("jump_circles", m -> m.setEnabled(false));
		command(mc, "time set 18000");
		with("fireflies", m -> m.setEnabled(true));
		steps.add(() -> mc.player.setXRot(5f));
		steps.add(() -> {
		});
		steps.add(() -> shot("30-fireflies"));
		with("fireflies", m -> m.setEnabled(false));
		command(mc, "time set 6000");
		// Ported from Nocturne 1.1, switched on from Nocturne's own modules
		with("spotify_hud", m -> m.setEnabled(true));
		with("aura", m -> m.setEnabled(true));
		steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		steps.add(() -> {
		});
		steps.add(() -> {
		});
		steps.add(() -> shot("20-spotify-hud"));
		// Combat modules: a real hit on a still mob, in survival with low health.
		with("spotify_hud", m -> m.setEnabled(false));
		with("aura", m -> m.setEnabled(false));
		// Trails and the halo: walk the player sideways a few ticks so the ribbon has length.
		command(mc, "time set 18000");
		with("trails", m -> m.setEnabled(true));
		with("cosmetics", m -> {
			set(m, "wings", "false");
			set(m, "halo", "true");
			m.setEnabled(true);
		});
		with("trails", m -> set(m, "length", "3.0"));
		steps.add(() -> mc.player.setXRot(40f));
		for (int i = 0; i < 3; i++) steps.add(() -> mc.player.setPos(mc.player.getX() - 1.2, mc.player.getY(), mc.player.getZ() - 1.0));
		steps.add(() -> shot("21-trails-halo"));
		command(mc, "time set 6000");
		with("trails", m -> {
			set(m, "length", "1.2");
			m.setEnabled(false);
		});
		with("cosmetics", m -> {
			set(m, "wings", "true");
			set(m, "halo", "false");
			m.setEnabled(false);
		});
		steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		for (String id : new String[]{"target_hud", "reach_display", "combat_timer", "hit_sounds", "low_health", "totem_pops"}) {
			with(id, m -> m.setEnabled(true));
		}
		command(mc, "gamemode survival");
		command(mc, "summon minecraft:husk ~-2.6 ~ ~ {NoAI:1b,PersistenceRequired:1b,Health:40f,Attributes:[{id:\"minecraft:max_health\",base:40d}]}");
		command(mc, "damage @s 13");
		steps.add(() -> mc.player.setXRot(10f));
		steps.add(() -> {
			net.minecraft.world.entity.Entity target = null;
			for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() == net.minecraft.world.entity.EntityType.HUSK) target = e;
			}
			if (target == null) {
				Nocturne.LOG.error("World self-test: no husk to hit");
				return;
			}
			mc.gameMode.attack(mc.player, target);
			mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
		});
		steps.add(() -> {
		});
		steps.add(() -> shot("40-combat"));
		command(mc, "gamemode creative");
		command(mc, "kill @e[type=minecraft:husk]");
		visuals(mc);
		steps.add(() -> {
			Nocturne.LOG.info("World self-test finished");
			mc.stop();
		});
	}

	/** Crystal PvP and Anchor PvP: what is shown, and that the optimizers only ever change what is shown. */
	private void pvp(Minecraft mc) {
		var near = new net.minecraft.core.BlockPos(-1, -60, 3);
		var far = new net.minecraft.core.BlockPos(4, -60, 11);
		command(mc, "difficulty peaceful");
		command(mc, "gamemode creative");
		command(mc, "tp @s 0.5 -60 -1.5 0 0");
		command(mc, "kill @e[type=!minecraft:player]");
		command(mc, "fill -8 -60 -2 8 -55 14 minecraft:air");
		command(mc, "clear @s");
		command(mc, "give @s minecraft:end_crystal 40");
		command(mc, "give @s minecraft:respawn_anchor 16");
		command(mc, "give @s minecraft:glowstone 4");
		// One obsidian and crystal in sight, one of each behind a wall: the second must never be reported.
		command(mc, "setblock 1 -60 4 minecraft:obsidian");
		command(mc, "summon minecraft:end_crystal 1.5 -59 4.5 {ShowBottom:0b}");
		command(mc, "fill -6 -60 6 -2 -57 6 minecraft:stone");
		command(mc, "setblock -4 -60 8 minecraft:obsidian");
		command(mc, "summon minecraft:end_crystal -3.5 -59 8.5 {ShowBottom:0b}");
		command(mc, "setblock -1 -60 3 minecraft:respawn_anchor[charges=2]");
		command(mc, "setblock 4 -60 11 minecraft:respawn_anchor[charges=1]");
		for (String id : new String[]{"crystal_hud", "crystal_counter", "crystal_range", "obsidian_finder",
				"anchor_hud", "anchor_counter", "glowstone_warning", "anchor_visuals"}) {
			with(id, m -> m.setEnabled(true));
		}
		steps.add(() -> {
		});
		steps.add(() -> shot("70-pvp-hud"));
		with("crystal_optimizer", m -> m.setEnabled(true));
		with("anchor_optimizer", m -> m.setEnabled(true));
		// Out of reach: the server refuses, everything must come back on its own.
		command(mc, "summon minecraft:end_crystal 0.5 -59 13.5 {ShowBottom:0b,Tags:[\"far\"]}");
		steps.add(() -> {
			var crystal = crystalAt(mc, 13.5);
			mc.gameMode.attack(mc.player, crystal);
			check("far crystal hidden at once", dev.nocturne.client.module.Hooks.crystalOptimizer.isHidden(crystal));
		});
		steps.add(() -> {
			var crystal = crystalAt(mc, 13.5);
			check("refused crystal drawn again", crystal != null && !dev.nocturne.client.module.Hooks.crystalOptimizer.isHidden(crystal));
		});
		steps.add(() -> {
			use(mc, far);
			check("far anchor hidden at once", dev.nocturne.client.module.Hooks.anchorOptimizer.isHidden(far));
			check("far anchor still in the world", mc.level.getBlockState(far).is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR));
		});
		steps.add(() -> {
			check("refused anchor drawn again", !dev.nocturne.client.module.Hooks.anchorOptimizer.isHidden(far)
					&& mc.level.getBlockState(far).is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR));
			var crystal = crystalAt(mc, 4.5);
			mc.gameMode.attack(mc.player, crystal);
			check("near crystal hidden at once", dev.nocturne.client.module.Hooks.crystalOptimizer.isHidden(crystal));
			check("near crystal still an entity until the server answers", !crystal.isRemoved());
			shot("71-crystal-hit");
		});
		steps.add(() -> {
			check("server removed the crystal", crystalAt(mc, 4.5) == null);
			mc.player.getInventory().setSelectedSlot(2);
		});
		steps.add(() -> {
			use(mc, near);
			shot("72-anchor-charged");
		});
		steps.add(() -> {
			check("glowstone charged the anchor", mc.level.getBlockState(near).getOptionalValue(
					net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE).orElse(0) == 3);
			mc.player.getInventory().setSelectedSlot(3);
		});
		steps.add(() -> {
			use(mc, near);
			check("set off anchor hidden at once", dev.nocturne.client.module.Hooks.anchorOptimizer.isHidden(near));
			check("set off anchor left to the server", mc.level.getBlockState(near).is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR));
		});
		steps.add(() -> {
			check("server exploded the anchor", mc.level.getBlockState(near).isAir());
			check("nothing left pending", !dev.nocturne.client.module.Hooks.anchorOptimizer.isHidden(near));
		});
		for (boolean through : new boolean[]{false, true}) {
			command(mc, "kill @e[type=minecraft:end_crystal]");
			command(mc, "fill -4 -63 -2 4 -61 6 minecraft:stone");
			command(mc, "setblock 0 -60 2 minecraft:obsidian");
			command(mc, "summon minecraft:end_crystal 0.5 -59 2.5 {ShowBottom:0b}");
			command(mc, "tp @s 0.5 -60 0.5 0 0");
			with("crystal_optimizer", m -> set(m, "click_through", Boolean.toString(through)));
			steps.add(() -> {
				mc.player.getInventory().setSelectedSlot(0);
				aim(mc, crystalAt(mc, 2.5));
				check("crosshair on the crystal", mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult);
				click(mc, "startAttack");
				check("crystal hit", dev.nocturne.client.module.Hooks.crystalOptimizer.isHidden(crystalAt(mc, 2.5)));
				click(mc, "startUseItem");
			});
			steps.add(() -> check("click through " + through + ": new crystal " + (through ? "placed" : "not placed"),
					(crystalAt(mc, 2.5) != null) == through));
		}
		steps.add(() -> {
			dev.nocturne.client.module.Hooks.crystalOptimizer.setOptedOut(true);
			var crystal = crystalAt(mc, 2.5);
			aim(mc, crystal);
			click(mc, "startAttack");
			check("server opt-out: crystal stays drawn", crystal != null && !dev.nocturne.client.module.Hooks.crystalOptimizer.isHidden(crystal));
			dev.nocturne.client.module.Hooks.crystalOptimizer.setOptedOut(false);
		});
		for (var page : new String[]{"crystal_optimizer", "anchor_optimizer"}) {
			steps.add(() -> {
				var gui = new dev.nocturne.client.ui.screen.ClickGuiScreen(null);
				mc.setScreen(gui);
				gui.openModule(nocturne.modules().get(page));
			});
			steps.add(() -> shot("73-gui-" + page));
			steps.add(() -> mc.setScreen(null));
		}
	}

	private static net.minecraft.world.entity.boss.enderdragon.EndCrystal crystalAt(Minecraft mc, double z) {
		for (var entity : mc.level.entitiesForRendering()) {
			if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal crystal && Math.abs(crystal.getZ() - z) < 0.1) return crystal;
		}
		return null;
	}

	private static void use(Minecraft mc, net.minecraft.core.BlockPos pos) {
		mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
				net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
	}

	/** Looks from the eyes down onto the near side of a crystal, then picks as a frame would. */
	private static void aim(Minecraft mc, net.minecraft.world.entity.Entity crystal) {
		mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, crystal.position().add(0, 0.2, -0.4));
		mc.gameRenderer.pick(1.0F);
		Nocturne.LOG.info("PVPAIM eye {} look {} hit {}", mc.player.getEyePosition(), mc.player.getLookAngle(), mc.hitResult.getType());
	}

	/** The real click handlers, so the mixins on them are exercised. */
	private static void click(Minecraft mc, String handler) {
		try {
			var method = Minecraft.class.getDeclaredMethod(handler);
			method.setAccessible(true);
			method.invoke(mc);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Cosmos, one part at a time: sky, weapons, kills, stars. */
	/** Your constellation, the Cosmos page, and another Nocturne player next to you with their own planet. */
	private void stars(Minecraft mc) {
		var luna = java.util.UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
		command(mc, "time set 18000");
		with("cosmos", m -> set(m, "world", "CRYSTAL"));
		steps.add(() -> look(mc, 52, -34));
		pause(2);
		steps.add(() -> shot("cosmos-stars-none"));
		steps.add(() -> {
			mc.options.hideGui = false;
			dev.nocturne.client.cosmos.Constellation.get().lightForTest(60, 12, 14);
		});
		steps.add(() -> shot("cosmos-stars-new"));
		pause(4);
		steps.add(() -> shot("cosmos-stars-some"));
		command(mc, "time set 6000");
		pause(2);
		steps.add(() -> shot("cosmos-stars-day"));
		steps.add(() -> {
			nocturne.modules().get("online").setEnabled(true);
			ChatDemo.install();
			for (var friend : dev.nocturne.client.online.ChatService.get().friends()) {
				if (friend.uuid() == null) continue;
				dev.nocturne.client.online.NocturneOnline.lookForTest(java.util.UUID.fromString(friend.uuid().replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5")),
						dev.nocturne.client.cosmetic.Look.fromJson(com.google.gson.JsonParser.parseString("{\"stars\":\"7fff\"}").getAsJsonObject()));
			}
			dev.nocturne.client.online.NocturneOnline.lookForTest(luna, dev.nocturne.client.cosmetic.Look.fromJson(
					com.google.gson.JsonParser.parseString("{\"cosmos_weapon\":\"lava\",\"cosmos_armor\":\"galaxy\"}").getAsJsonObject()));
			var other = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(luna, "Luna"));
			other.snapTo(300.5, 110, 297.5, 20, 0);
			other.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
			other.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
			mc.level.addEntity(other);
			look(mc, 180, 5);
		});
		pause(2);
		steps.add(() -> shot("cosmos-stars-friend"));
		var gui = new dev.nocturne.client.ui.screen.ClickGuiScreen[1];
		steps.add(() -> {
			gui[0] = new dev.nocturne.client.ui.screen.ClickGuiScreen(null);
			mc.setScreen(gui[0]);
			gui[0].navigate(dev.nocturne.client.ui.navigation.Nav.COSMOS);
		});
		pause(3);
		steps.add(() -> shot("cosmos-stars-page"));
		steps.add(() -> ((dev.nocturne.client.ui.screen.page.CosmosPage) gui[0].currentPage()).turnForTest());
		pause(1);
		steps.add(() -> shot("cosmos-stars-page-friend"));
		steps.add(() -> mc.setScreen(null));
	}

	private void cosmos(Minecraft mc, String part) {
		command(mc, "gamemode creative");
		command(mc, "difficulty peaceful");
		command(mc, "weather clear");
		command(mc, "gamerule send_command_feedback false");
		command(mc, "tp @s 300.5 110 300.5 180 -14");
		pause(8);
		command(mc, "fill 285 109 285 315 109 315 minecraft:smooth_stone");
		command(mc, "tp @s 300.5 110 300.5 180 -14");
		command(mc, "kill @e[type=!minecraft:player]");
		command(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
		steps.add(() -> {
			mc.player.getInventory().setSelectedSlot(0);
			mc.gui.getChat().clearMessages(true);
			mc.options.hideGui = !part.startsWith("weapons");
		});
		with("cosmos", m -> {
			for (String id : new String[]{"sky", "kills", "weapons", "stars"}) set(m, id, Boolean.toString(part.startsWith(id)));
			for (String id : new String[]{"light_sky", "armor"}) set(m, id, "false");
			m.setEnabled(true);
		});
		if (part.equals("sky")) {
			command(mc, "time set 18000");
			for (var world : dev.nocturne.client.cosmos.CosmosWorld.values()) {
				with("cosmos", m -> set(m, "world", world.name()));
				pause(7);
				steps.add(() -> shot("cosmos-sky-" + world.id()));
			}
			with("cosmos", m -> set(m, "world", "GALAXY"));
			command(mc, "tp @s 300.5 110 300.5 -38 -18");
			pause(7);
			steps.add(() -> shot("cosmos-sky-companion"));
			command(mc, "tp @s 300.5 110 300.5 180 -14");
			for (int time : new int[]{6000, 12500}) {
				command(mc, "time set " + time);
				pause(3);
				steps.add(() -> shot("cosmos-sky-time-" + time));
			}
			with("cosmos", m -> set(m, "light_sky", "true"));
			command(mc, "time set 18000");
			pause(5);
			steps.add(() -> shot("cosmos-sky-light"));
		}
		if (part.startsWith("kills")) {
			boolean night = part.endsWith("night");
			command(mc, "difficulty easy");
			command(mc, "time set " + (night ? 18000 : 6000));
			for (var finisher : dev.nocturne.client.cosmos.Finisher.values()) {
				String world = java.util.Arrays.stream(dev.nocturne.client.cosmos.CosmosWorld.values()).filter(w -> w.finisher == finisher).findFirst().orElseThrow().name();
				with("cosmos", m -> set(m, "world", world));
				command(mc, "kill @e[type=!player]");
				command(mc, "summon minecraft:zombie 300.5 110 " + (night ? 295.5 : 297.3) + " {NoAI:1b,Silent:1b,equipment:{chest:{id:\"minecraft:diamond_chestplate\"},mainhand:{id:\"minecraft:iron_sword\"}}}");
				pause(3);
				steps.add(() -> look(mc, 180, 2));
				steps.add(() -> {
					look(mc, 180, 2);
					var victim = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, mc.player.getBoundingBox().inflate(16)).getFirst();
					Nocturne.get().bus().post(new dev.nocturne.client.core.event.AttackEvent(victim, System.currentTimeMillis()));
					mc.player.connection.sendCommand("kill @e[type=zombie]");
					burst("cosmos-kill-" + finisher.name().toLowerCase(), 11, finisher == dev.nocturne.client.cosmos.Finisher.CONSTELLATION ? 3 : 2);
				});
				pause(4);
				if (!night) {
					with("cosmos", m -> {
						((dev.nocturne.client.cosmos.CosmosModule) m).preview(true);
						burst("cosmos-short-" + finisher.name().toLowerCase(), 5, 2);
					});
					pause(2);
				}
			}
		}
		if (part.equals("stars")) stars(mc);
		if (part.equals("weaponsblades")) {
			command(mc, "time set 6000");
			with("cs_knives", m -> m.setEnabled(true));
			for (String[] knife : new String[][]{{"KARAMBIT", "LAVA"}, {"KARAMBIT", "GALAXY"}, {"BUTTERFLY", "HOLOGRAM"}, {"M9_BAYONET", "OBSIDIAN"}}) {
				with("cs_knives", m -> set(m, "knife", knife[0]));
				with("cosmos", m -> set(m, "world", knife[1]));
				steps.add(() -> look(mc, 180, 5));
				steps.add(() -> mc.setScreen(null));
				steps.add(() -> shot("cosmos-knife-" + knife[0].toLowerCase() + "-" + knife[1].toLowerCase()));
			}
			with("cs_knives", m -> m.setEnabled(false));
			with("cosmetics", m -> m.setEnabled(true));
			steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			for (String[] katana : new String[][]{{"KURO", "LAVA"}, {"ODACHI", "GALAXY"}, {"SHIRO", "CRYSTAL"}}) {
				with("cosmetics", m -> set(m, "blade", katana[0]));
				with("cosmos", m -> set(m, "world", katana[1]));
				steps.add(() -> mc.setScreen(null));
				pause(1);
				steps.add(() -> shot("cosmos-katana-" + katana[0].toLowerCase() + "-" + katana[1].toLowerCase()));
			}
			with("cosmetics", m -> {
				set(m, "blade", "NONE");
				m.setEnabled(false);
			});
			steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		}
		if (part.equals("weapons")) {
			command(mc, "time set 6000");
			for (String item : new String[]{"diamond_sword", "netherite_axe", "mace", "trident"}) {
				command(mc, "item replace entity @s hotbar.0 with minecraft:" + item);
				for (var world : dev.nocturne.client.cosmos.CosmosWorld.values()) {
					if (!item.equals("diamond_sword") && world.ordinal() % 3 != 0) continue;
					with("cosmos", m -> set(m, "world", world.name()));
					steps.add(() -> look(mc, 180, 5));
					steps.add(() -> shot("cosmos-weapon-" + item + "-" + world.id()));
				}
			}
			command(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
			for (String world : new String[]{"LAVA", "GALAXY"}) {
				with("cosmos", m -> set(m, "world", world));
				pause(2);
				steps.add(() -> {
					look(mc, 180, 5);
					mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
					burst("cosmos-swing-" + world.toLowerCase(), 4, 1);
				});
			}
			with("cosmos", m -> set(m, "armor", "true"));
			for (String piece : new String[]{"head minecraft:diamond_helmet", "chest minecraft:netherite_chestplate", "legs minecraft:diamond_leggings", "feet minecraft:diamond_boots"}) {
				command(mc, "item replace entity @s armor." + piece.replace(" ", " with "));
			}
			steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			for (String world : new String[]{"GALAXY", "LAVA", "CRYSTAL"}) {
				with("cosmos", m -> set(m, "world", world));
				steps.add(() -> look(mc, 180, 5));
				steps.add(() -> shot("cosmos-armor-" + world.toLowerCase()));
			}
			steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			command(mc, "clear @s");
		}
	}

	/** Set just before a picture: the mouse of whoever uses the computer turns the camera. */
	private static void look(Minecraft mc, float yaw, float pitch) {
		mc.player.setYRot(yaw);
		mc.player.setXRot(pitch);
	}

	private void pause(int steps) {
		for (int i = 0; i < steps; i++) this.steps.add(() -> {
		});
	}

	/** Social, cosmetics, PvP and extras, with a second player that only exists on this screen. */
	private void social(Minecraft mc) {
		command(mc, "gamemode creative");
		command(mc, "time set 6000");
		command(mc, "weather clear");
		command(mc, "tp @s 300 200 300 0 10");
		for (int i = 0; i < 6; i++) steps.add(() -> {
		});
		command(mc, "fill 285 199 285 315 199 315 minecraft:smooth_stone");
		command(mc, "tp @s 300 200 300 0 10");
		command(mc, "kill @e[type=!player]");
		command(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
		steps.add(() -> {
			mc.player.setXRot(10);
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
		});
		with("cosmetics", m -> {
			m.setEnabled(true);
			set(m, "crown", "false");
			set(m, "companion", "false");
			set(m, "wings", "true");
		});
		for (String wing : new String[]{"FEATHER", "ANGEL", "DEMON", "DRAGON", "BUTTERFLY"}) {
			with("cosmetics", m -> set(m, "wing_style", wing));
			steps.add(() -> shot("wing-" + wing.toLowerCase()));
		}
		with("cosmetics", m -> set(m, "wings", "false"));
		String[] hats = {"CROWN", "STRAW_HAT", "SANTA_HAT", "HEADSET", "WITCH_HAT", "MACE_HEAD", "ELYTRA_HEAD", "CRYSTAL_HEAD", "SWORD_HEAD"};
		String[] blades = {"KURO", "SHIRO", "CHI", "KIN", "ODACHI", "KORI", "HONO", "NEON", "JADE"};
		String[] pets = {"MINI", "WOLF", "CAT", "FOX", "BEE", "ALLAY", "AXOLOTL", "CHICK", "LUTIN"};
		for (int i = 0; i < hats.length; i++) {
			int n = i;
			with("cosmetics", m -> {
				set(m, "hat", hats[n]);
				set(m, "blade", blades[n]);
				set(m, "pet", pets[n]);
			});
			steps.add(() -> {
			});
			steps.add(() -> {
				check("pet " + pets[n], dev.nocturne.client.cosmetic.Pets.count() == 1);
				shot("cosmetics-" + n);
			});
		}
		with("cosmetics", m -> {
			set(m, "hat", "NONE");
			set(m, "blade", "NONE");
			set(m, "pet", "NONE");
			m.setEnabled(false);
		});
		steps.add(() -> check("pets removed", dev.nocturne.client.cosmetic.Pets.count() == 0));
		with("jump_circles", m -> m.setEnabled(true));
		for (String effect : new String[]{"SPARKLES", "SHOCKWAVE", "BLOCKS", "HEARTS", "PETALS", "FLAMES", "NOTES", "STARS", "SNOW", "RAINBOW", "BUTTERFLIES", "LEAVES", "BILLS",
				"SPIRAL", "FIREFLIES", "GALAXY", "BOLT", "BUBBLES", "FAIRY", "HALO"}) {
			with("jump_circles", m -> set(m, "effect", effect));
			steps.add(() -> {
				mc.player.jumpFromGround();
				burst("jump-" + effect.toLowerCase(), 3, 6);
			});
		}
		with("jump_circles", m -> m.setEnabled(false));

		net.minecraft.client.player.RemotePlayer[] other = new net.minecraft.client.player.RemotePlayer[1];
		steps.add(() -> {
			other[0] = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Alex"));
			other[0].setId(-77);
			var look = mc.player.getLookAngle().yRot((float) Math.PI / 2).multiply(1, 0, 1).normalize();
			other[0].snapTo(mc.player.getX() + look.x * 2.5, mc.player.getY(), mc.player.getZ() + look.z * 2.5, mc.player.getYRot() + 180, 0);
			other[0].setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
			mc.level.addEntity(other[0]);
		});
		for (var type : new dev.nocturne.client.emote.EmoteType[]{dev.nocturne.client.emote.EmoteType.HIGH_FIVE, dev.nocturne.client.emote.EmoteType.FIST_BUMP,
				dev.nocturne.client.emote.EmoteType.DUO_DANCE, dev.nocturne.client.emote.EmoteType.DUO_HUG, dev.nocturne.client.emote.EmoteType.PIGGYBACK,
				dev.nocturne.client.emote.EmoteType.ROCK_PAPER_SCISSORS}) {
			steps.add(() -> {
				dev.nocturne.client.emote.DuoEmotes.start(mc.player.getUUID(), other[0].getUUID(), type, 5);
				burst("duo-" + type.getId(), 5, 17);
			});
			steps.add(() -> check("duo " + type.getId(), dev.nocturne.client.emote.DuoEmotes.playing(mc.player.getUUID())));
		}
		steps.add(() -> dev.nocturne.client.emote.EmoteManager.getInstance().setLocalEmote(dev.nocturne.client.emote.EmoteType.NONE));
		steps.add(() -> check("duo stopped", !dev.nocturne.client.emote.DuoEmotes.playing(other[0].getUUID())));

		with("chat_bubbles", m -> m.setEnabled(true));
		steps.add(() -> {
			mc.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("<" + mc.player.getName().getString() + "> Bonjour, voici une bulle de chat assez longue !"));
			dev.nocturne.client.module.utility.ChatBubblesModule.say(other[0], "Salut", 6000);
		});
		steps.add(() -> shot("bubbles"));
		steps.add(() -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			mc.player.setYRot(mc.player.getYRot() - 90);
		});
		with("transparent_players", m -> m.setEnabled(true));
		with("hitboxes", m -> m.setEnabled(true));
		steps.add(() -> shot("transparent"));
		with("transparent_players", m -> m.setEnabled(false));
		steps.add(() -> other[0].hurtTime = 60);
		steps.add(() -> shot("hitbox-hurt"));
		with("hitboxes", m -> m.setEnabled(false));
		steps.add(() -> mc.level.removeEntity(-77, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
		with("training_dummy", m -> m.setEnabled(true));
		for (int i = 0; i < 3; i++) {
			steps.add(() -> mc.level.entitiesForRendering().forEach(e -> {
				if (dev.nocturne.client.module.combat.TrainingDummyModule.is(e)) mc.gameMode.attack(mc.player, e);
			}));
		}
		steps.add(() -> shot("dummy"));
		with("training_dummy", m -> m.setEnabled(false));
		with("kill_title", m -> {
			m.setEnabled(true);
			((dev.nocturne.client.module.combat.KillTitleModule) m).show("Steve");
		});
		steps.add(() -> shot("kill-title"));
		with("kill_title", m -> m.setEnabled(false));
		for (var style : dev.nocturne.client.module.utility.PaymentsModule.PayStyle.values()) {
			with("payments", m -> {
				m.setEnabled(true);
				set(m, "style", style.name());
				((dev.nocturne.client.module.utility.PaymentsModule) m).receive(new dev.nocturne.client.module.utility.PaymentsModule.Payment("Steve", 1_500_000));
			});
			steps.add(() -> {
			});
			steps.add(() -> shot("pay-" + style.name().toLowerCase()));
		}
		with("payments", m -> m.setEnabled(false));

		with("menu_music", m -> m.setEnabled(true));
		steps.add(() -> mc.setScreen(new dev.nocturne.client.ui.screen.ClickGuiScreen(null)));
		for (int i = 0; i < 3; i++) steps.add(() -> {
		});
		steps.add(() -> mc.setScreen(null));
		with("menu_music", m -> m.setEnabled(false));
	}

	private static void check(String what, boolean ok) {
		Nocturne.LOG.info("PVPCHECK {} {}", ok ? "PASS" : "FAIL", what);
	}

	/** A flat creative world with commands, on first run. */
	private static void createWorld(Minecraft mc) {
		var settings = new net.minecraft.world.level.LevelSettings(WORLD, net.minecraft.world.level.GameType.CREATIVE, false,
				net.minecraft.world.Difficulty.NORMAL, true,
				new net.minecraft.world.level.gamerules.GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS),
				net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
		mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new net.minecraft.world.level.levelgen.WorldOptions(0L, false, false),
				registries -> registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
						.getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT).value().createWorldDimensions(),
				mc.screen);
	}

	/** Each visual module, off then on, in a scene that shows its effect. */
	private void visuals(Minecraft mc) {
		// Slimes on a flat world push the player out of the scene.
		command(mc, "difficulty peaceful");
		command(mc, "tp @s 0.5 -60 0.5 0 0");
		command(mc, "time set 6000");
		command(mc, "fill -6 -60 3 6 -56 8 minecraft:air");
		command(mc, "item replace entity @s weapon.offhand with minecraft:shield");
		command(mc, "item replace entity @s armor.head with minecraft:carved_pumpkin");
		command(mc, "item replace entity @s armor.chest with minecraft:diamond_chestplate");
		command(mc, "gamemode survival");
		command(mc, "effect give @s minecraft:resistance 600 4 true");
		command(mc, "effect give @s minecraft:regeneration 600 4 true");
		steps.add(() -> {
			mc.player.getInventory().setSelectedSlot(0);
			mc.player.setXRot(0f);
		});
		steps.add(() -> shot("50-pumpkin-vanilla"));
		toggle("no_pumpkin", "50-pumpkin-hidden");
		command(mc, "item replace entity @s armor.head with minecraft:diamond_helmet");
		steps.add(() -> shot("51-hand-vanilla"));
		toggle("short_swords", "51-short-sword");
		toggle("low_shield", "51-low-shield");
		toggle("armor_bar", "52-armor-bar");
		command(mc, "setblock ~ ~ ~ minecraft:fire");
		steps.add(() -> {
		});
		steps.add(() -> shot("53-fire-vanilla"));
		with("low_fire", m -> m.setEnabled(true));
		steps.add(() -> shot("53-fire-low"));
		with("low_fire", m -> set(m, "hide_fire", "true"));
		steps.add(() -> shot("53-fire-none"));
		with("low_fire", m -> m.setEnabled(false));
		command(mc, "setblock ~ ~ ~ minecraft:air");
		command(mc, "gamemode creative");
		command(mc, "tp @s 0.5 -60 0.5 0 0");
		command(mc, "fill -3 -60 4 -1 -58 4 minecraft:glass");
		command(mc, "fill 0 -60 4 1 -58 4 minecraft:red_stained_glass");
		command(mc, "fill 2 -60 4 3 -58 4 minecraft:blue_stained_glass_pane");
		steps.add(() -> shot("54-glass-vanilla"));
		with("clear_glass", m -> m.setEnabled(true));
		steps.add(() -> {
		});
		steps.add(() -> {
		});
		steps.add(() -> shot("54-glass-clear"));
		with("clear_glass", m -> m.setEnabled(false));
		command(mc, "item replace entity @s hotbar.0 with minecraft:totem_of_undying");
		with("totem_style", m -> m.setEnabled(true));
		steps.add(() -> {
		});
		steps.add(() -> shot("55-totem-moon"));
		with("totem_style", m -> set(m, "style", "GEM"));
		steps.add(() -> {
		});
		steps.add(() -> shot("55-totem-gem"));
		with("totem_style", m -> m.setEnabled(false));
		command(mc, "setblock 0 -60 -4 minecraft:chest");
		command(mc, "item replace block 0 -60 -4 container.0 with minecraft:golden_apple 8");
		command(mc, "gamemode survival");
		for (String id : new String[]{"", "dark_inventory", "transparent_gui", "clean_containers"}) {
			if (!id.isEmpty()) with(id, m -> m.setEnabled(true));
			steps.add(() -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
			steps.add(() -> {
				shot("56-inventory-" + (id.isEmpty() ? "vanilla" : id));
			});
			steps.add(() -> mc.setScreen(null));
			if (!id.isEmpty()) with(id, m -> m.setEnabled(false));
		}
		command(mc, "gamemode creative");
		command(mc, "say chat background");
		steps.add(() -> shot("56-chat-vanilla"));
		with("better_chat", m -> {
			set(m, "background", "0");
			m.setEnabled(true);
		});
		steps.add(() -> shot("56-chat-clear"));
		with("better_chat", m -> m.setEnabled(false));
		command(mc, "time set 6000");
		steps.add(() -> mc.player.setXRot(-20f));
		with("custom_time", m -> {
			set(m, "hour", "0");
			m.setEnabled(true);
		});
		steps.add(() -> {
		});
		steps.add(() -> shot("57-custom-time-midnight"));
		with("custom_time", m -> m.setEnabled(false));
		steps.add(() -> {
		});
		steps.add(() -> shot("57-custom-time-off"));
		with("custom_weather", m -> {
			set(m, "weather", "RAIN");
			m.setEnabled(true);
		});
		steps.add(() -> shot("58-custom-weather-rain"));
		with("custom_weather", m -> m.setEnabled(false));
		steps.add(() -> mc.player.setXRot(0f));
		command(mc, "tp @s 0.5 -60 0.5 180 0");
		steps.add(() -> mc.options.renderDistance().set(3));
		steps.add(() -> {
		});
		steps.add(() -> shot("59-fog-vanilla"));
		toggle("no_fog", "59-fog-off");
		steps.add(() -> mc.options.renderDistance().set(12));
		command(mc, "fill -8 -60 -20 8 -54 -2 minecraft:water");
		command(mc, "tp @s 0.5 -59 -3.5 180 0");
		steps.add(() -> {
		});
		steps.add(() -> shot("60-water-vanilla"));
		toggle("clear_water", "60-water-clear");
		command(mc, "fill -8 -60 -20 8 -54 -2 minecraft:air");
	}

	/** Enables a module, photographs the result and disables it again. */
	private void toggle(String id, String name) {
		with(id, m -> m.setEnabled(true));
		steps.add(() -> shot(name));
		with(id, m -> m.setEnabled(false));
	}

	private int voyageTick = -1, voyagePhase, voyageFrame;
	private java.net.ServerSocket silent;
	private long clicked;

	/** Cosmos "voyage": films the way into a world, the way back, and a server that does not answer. */
	private void voyage(Minecraft mc) {
		if (voyageTick < 0) {
			if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
			mc.options.pauseOnLostFocus = false;
			nocturne.preferences().voyage.set(System.getenv("NOCTURNE_TEST_NO_VOYAGE") == null);
			mc.setScreen(new dev.nocturne.client.ui.screen.WorldsScreen(new net.minecraft.client.gui.screens.TitleScreen()));
			voyageTick = 0;
			return;
		}
		voyageTick++;
		if (voyagePhase == 0 && voyageTick == 40) {
			clicked = System.nanoTime();
			((dev.nocturne.client.ui.screen.WorldsScreen) mc.screen).joinForTest(WORLD);
			next(1);
		} else if (voyagePhase == 1) {
			film("in", voyageFrame < 9 ? 2 : 5);
			if (mc.level != null && mc.screen == null) {
				Nocturne.LOG.info("World self-test: in the world {} ms after the click", (System.nanoTime() - clicked) / 1_000_000);
				next(2);
			}
		} else if (voyagePhase == 2) {
			film("land", 1);
			if (voyageTick > 14) next(3);
		} else if (voyagePhase == 3) {
			// The real one holds the thread: this stands in for it.
			if (voyageTick == 60) mc.setScreen(new net.minecraft.client.gui.screens.GenericMessageScreen(net.minecraft.network.chat.Component.translatable("menu.savingLevel")));
			if (voyageTick > 60) film("orbit", 2);
			if (voyageTick > 70) {
				next(4);
				mc.disconnectFromWorld(net.minecraft.network.chat.Component.empty());
			}
		} else if (voyagePhase == 4) {
			film("out", 2);
			if (voyageTick > 34) {
				next(5);
				var servers = new dev.nocturne.client.ui.screen.MultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen());
				mc.setScreen(servers);
				try {
					// Takes the call and never answers.
					silent = new java.net.ServerSocket(0, 5, java.net.InetAddress.getLoopbackAddress());
				} catch (java.io.IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
				servers.submitForTest("DIRECT", "", "127.0.0.1:" + silent.getLocalPort());
			}
		} else if (voyagePhase == 5) {
			film("server", voyageFrame < 12 ? 2 : 8);
			if (voyageTick > 60) mc.stop();
		}
	}

	private void next(int phase) {
		Nocturne.LOG.info("World self-test: voyage phase {} after {} ticks", phase, voyageTick);
		voyagePhase = phase;
		voyageTick = voyageFrame = 0;
	}

	private void film(String name, int every) {
		if (voyageTick % every == 0) shot(String.format("cosmos-voyage-%d-%s-%02d", voyagePhase, name, voyageFrame++));
	}

	void tick(Minecraft mc) {
		if ("voyage".equals(System.getenv("NOCTURNE_TEST_COSMOS"))) {
			voyage(mc);
			return;
		}
		if (!opened) {
			if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
			opened = true;
			// The run takes minutes: clicking another window must not pause it.
			mc.options.pauseOnLostFocus = false;
			Nocturne.LOG.info("World self-test: opening {}", WORLD);
			if (mc.getLevelSource().levelExists(WORLD)) {
				mc.createWorldOpenFlows().openWorld(WORLD, () -> Nocturne.LOG.error("World self-test: could not open {}", WORLD));
			} else {
				createWorld(mc);
			}
			return;
		}
		if (mc.getOverlay() != null || mc.player == null || mc.level == null || (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen)
				&& !(mc.screen instanceof dev.nocturne.client.ui.screen.ClickGuiScreen))) return;
		if (ready < 0) {
			ready = 0;
			return;
		}
		if (ready < 80) {
			if (++ready == 80) plan(mc);
			return;
		}
		if (burstRemaining > 0) {
			if (burstWait-- > 0) return;
			burstWait = burstEvery - 1;
			shot(burstName + "-" + burstFrame++);
			burstRemaining--;
			return;
		}
		if (++tick < STEP_TICKS || index >= steps.size()) return;
		tick = 0;
		Runnable step = steps.get(index++);
		Nocturne.LOG.info("World self-test step {}/{}", index, steps.size());
		try {
			step.run();
		} catch (RuntimeException e) {
			Nocturne.LOG.error("World self-test step failed", e);
		}
	}

	private void command(Minecraft mc, String command) {
		steps.add(() -> mc.player.connection.sendCommand(command));
	}

	private void with(String id, Consumer<Module> action) {
		steps.add(() -> {
			Module module = nocturne.modules().get(id);
			if (module == null) Nocturne.LOG.error("World self-test: no module {}", id);
			else action.accept(module);
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void set(Module module, String setting, String value) {
		var s = module.settings().get(setting);
		if (s instanceof dev.nocturne.client.module.setting.BoolSetting b) {
			b.set(Boolean.parseBoolean(value));
		} else if (s instanceof dev.nocturne.client.module.setting.EnumSetting e) {
			e.set(Enum.valueOf(e.value().getDeclaringClass(), value));
		} else if (s instanceof dev.nocturne.client.module.setting.NumberSetting n) {
			n.set(Double.parseDouble(value));
		}
	}

	private void burst(String name, int frames, int every) {
		burstName = name;
		burstFrame = 0;
		burstRemaining = frames;
		burstEvery = every;
		burstWait = 0;
	}

	private static void shot(String name) {
		Minecraft mc = Minecraft.getInstance();
		Screenshot.grab(mc.gameDirectory, "nocturne-worldtest-" + name + ".png", mc.getMainRenderTarget(), 1,
				message -> Nocturne.LOG.info("World self-test: {}", message.getString()));
	}
}
