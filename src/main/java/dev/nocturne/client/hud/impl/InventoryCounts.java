package dev.nocturne.client.hud.impl;

import dev.nocturne.client.hud.HudData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * One count of the counted items (arrows, pearls, golden apples, potions, totems, blocks) per game tick,
 * shared by the Item Counter element and the Totem Counter: the inventory is walked once per tick instead
 * of once per rendered frame and once more per tick. Game thread only.
 */
public final class InventoryCounts {
   public static final int ARROWS = 0;
   public static final int PEARLS = 1;
   public static final int GAPPLES = 2;
   public static final int POTIONS = 3;
   public static final int TOTEMS = 4;
   public static final int BLOCKS = 5;
   private static final int KINDS = 6;

   private static LocalPlayer countedFor;
   private static int countedAtTick = Integer.MIN_VALUE;
   private static final int[] COUNTS = new int[KINDS];
   private static final ItemStack[] ICONS = new ItemStack[KINDS];
   private static ItemStack[] defaultIcons;
   private static List<HudData.ItemCount> list = List.of();

   private InventoryCounts() {
   }

   private static ItemStack[] defaults() {
      if (defaultIcons == null) {
         defaultIcons = new ItemStack[]{
            new ItemStack(Items.ARROW), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.SPLASH_POTION),
            new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.COBBLESTONE)
         };
      }
      return defaultIcons;
   }

   static int kind(ItemStack st) {
      if (st.is(Items.ARROW) || st.is(Items.TIPPED_ARROW) || st.is(Items.SPECTRAL_ARROW)) {
         return ARROWS;
      } else if (st.is(Items.ENDER_PEARL)) {
         return PEARLS;
      } else if (st.is(Items.GOLDEN_APPLE) || st.is(Items.ENCHANTED_GOLDEN_APPLE)) {
         return GAPPLES;
      } else if (st.is(Items.SPLASH_POTION) || st.is(Items.LINGERING_POTION)) {
         return POTIONS;
      } else if (st.is(Items.TOTEM_OF_UNDYING)) {
         return TOTEMS;
      } else {
         return st.getItem() instanceof BlockItem ? BLOCKS : -1;
      }
   }

   /** Recounts when the player or the tick changed since the last call. */
   private static void refresh() {
      LocalPlayer p = Minecraft.getInstance().player;
      int tick = p == null ? Integer.MIN_VALUE : p.tickCount;
      if (p == countedFor && tick == countedAtTick) {
         return;
      }
      countedFor = p;
      countedAtTick = tick;
      java.util.Arrays.fill(COUNTS, 0);
      ItemStack[] def = defaults();
      System.arraycopy(def, 0, ICONS, 0, KINDS);
      if (p != null) {
         Inventory inv = p.getInventory();
         int biggestBlocks = 0;
         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            int k = st.isEmpty() ? -1 : kind(st);
            if (k >= 0) {
               COUNTS[k] += st.getCount();
               if (k == BLOCKS && st.getCount() > biggestBlocks) {
                  biggestBlocks = st.getCount();
                  ICONS[BLOCKS] = st;
               } else if (k == POTIONS || k == GAPPLES) {
                  ICONS[k] = st;
               }
            }
         }
      }
      List<HudData.ItemCount> out = new ArrayList<>(KINDS);
      for (int i = 0; i < KINDS; i++) {
         out.add(new HudData.ItemCount(HudData.COUNTED_ITEMS.get(i), ICONS[i], COUNTS[i]));
      }
      list = List.copyOf(out);
   }

   public static int count(int kind) {
      refresh();
      return COUNTS[kind];
   }

   /** The six counters, rebuilt at most once per tick. */
   public static List<HudData.ItemCount> all() {
      refresh();
      return list;
   }
}
