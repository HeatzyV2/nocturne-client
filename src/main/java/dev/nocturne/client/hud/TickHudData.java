package dev.nocturne.client.hud;

import java.util.List;

/**
 * The HUD's view of the game, refreshed once per client tick instead of once per rendered frame.
 *
 * <p>Values that only change with the game state (effects, armour, scoreboard, biome, ping, boss bars, item
 * counts, pickups, resource packs, facing, time) are read from the live source at most once per tick and
 * reused by every frame of that tick: at 240 FPS that is 12 frames sharing one inventory walk, one
 * scoreboard sort and their allocations. Values that must move smoothly between ticks (position, yaw,
 * pressed keys, cooldown bars interpolated with the partial tick, combat timers, the throttled minimap) are
 * passed through.
 *
 * <p>Game thread only, like the HUD itself.
 */
public final class TickHudData implements HudData {
   private final HudData live;
   private long tick;

   private long effectsAt = -1;
   private List<Effect> effects;
   private long armorAt = -1;
   private List<Armor> armor;
   private long heldAt = -1;
   private Armor held;
   private long sidebarAt = -1;
   private Sidebar sidebar;
   private long biomeAt = -1;
   private String biome;
   private long pingAt = -1;
   private int ping;
   private long serverAt = -1;
   private String server;
   private long renderDistanceAt = -1;
   private int renderDistance;
   private long bossAt = -1;
   private List<BossBar> bossBars;
   private long countsAt = -1;
   private List<ItemCount> itemCounts;
   private long pickupsAt = -1;
   private List<Pickup> pickups;
   private long packsAt = -1;
   private List<String> packs;
   private long facingAt = -1;
   private String facing;
   private long timeAt = -1;
   private long worldTime;

   public TickHudData(HudData live) {
      this.live = live;
   }

   /** A client tick ended: slow values are read again on their next use. */
   public void onTick() {
      this.tick++;
   }

   public long tick() {
      return this.tick;
   }

   // --- Passed through: change between ticks ---

   @Override
   public boolean inWorld() {
      return this.live.inWorld();
   }

   @Override
   public double x() {
      return this.live.x();
   }

   @Override
   public double y() {
      return this.live.y();
   }

   @Override
   public double z() {
      return this.live.z();
   }

   @Override
   public float yaw() {
      return this.live.yaw();
   }

   @Override
   public int inputMask() {
      return this.live.inputMask();
   }

   @Override
   public boolean sprinting() {
      return this.live.sprinting();
   }

   @Override
   public boolean sneaking() {
      return this.live.sneaking();
   }

   @Override
   public List<Cooldown> cooldowns() {
      return this.live.cooldowns();
   }

   @Override
   public Combat combat() {
      return this.live.combat();
   }

   @Override
   public Minimap minimap(int radius, boolean rotate) {
      return this.live.minimap(radius, rotate);
   }

   // --- Once per tick ---

   @Override
   public String facing() {
      if (this.facingAt != this.tick) {
         this.facing = this.live.facing();
         this.facingAt = this.tick;
      }
      return this.facing;
   }

   @Override
   public long worldTime() {
      if (this.timeAt != this.tick) {
         this.worldTime = this.live.worldTime();
         this.timeAt = this.tick;
      }
      return this.worldTime;
   }

   @Override
   public List<Effect> effects() {
      if (this.effectsAt != this.tick) {
         this.effects = this.live.effects();
         this.effectsAt = this.tick;
      }
      return this.effects;
   }

   @Override
   public List<Armor> armor() {
      if (this.armorAt != this.tick) {
         this.armor = this.live.armor();
         this.armorAt = this.tick;
      }
      return this.armor;
   }

   @Override
   public Armor heldItem() {
      if (this.heldAt != this.tick) {
         this.held = this.live.heldItem();
         this.heldAt = this.tick;
      }
      return this.held;
   }

   @Override
   public Sidebar sidebar() {
      if (this.sidebarAt != this.tick) {
         this.sidebar = this.live.sidebar();
         this.sidebarAt = this.tick;
      }
      return this.sidebar;
   }

   @Override
   public String biome() {
      if (this.biomeAt != this.tick) {
         this.biome = this.live.biome();
         this.biomeAt = this.tick;
      }
      return this.biome;
   }

   @Override
   public int ping() {
      if (this.pingAt != this.tick) {
         this.ping = this.live.ping();
         this.pingAt = this.tick;
      }
      return this.ping;
   }

   @Override
   public int renderDistance() {
      if (this.renderDistanceAt != this.tick) {
         this.renderDistance = this.live.renderDistance();
         this.renderDistanceAt = this.tick;
      }
      return this.renderDistance;
   }

   @Override
   public String serverAddress() {
      if (this.serverAt != this.tick) {
         this.server = this.live.serverAddress();
         this.serverAt = this.tick;
      }
      return this.server;
   }

   @Override
   public List<BossBar> bossBars() {
      if (this.bossAt != this.tick) {
         this.bossBars = this.live.bossBars();
         this.bossAt = this.tick;
      }
      return this.bossBars;
   }

   @Override
   public List<ItemCount> itemCounts() {
      if (this.countsAt != this.tick) {
         this.itemCounts = this.live.itemCounts();
         this.countsAt = this.tick;
      }
      return this.itemCounts;
   }

   @Override
   public List<Pickup> pickups() {
      if (this.pickupsAt != this.tick) {
         this.pickups = this.live.pickups();
         this.pickupsAt = this.tick;
      }
      return this.pickups;
   }

   @Override
   public List<String> resourcePacks() {
      if (this.packsAt != this.tick) {
         this.packs = this.live.resourcePacks();
         this.packsAt = this.tick;
      }
      return this.packs;
   }
}
