package com.yorunoken.speakNoBlocks;

import com.yorunoken.speakNoBlocks.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.HashSet;
import java.util.Set;

public class BlockHandler {
    private final MinecraftServer server;
    private final ServerPlayer sourcePlayer;
    private final Set<Block> targetBlocks;

    public BlockHandler(MinecraftServer server, ServerPlayer sourcePlayer, Set<Block> targetBlocks) {
        this.server = server;
        this.sourcePlayer = sourcePlayer;
        this.targetBlocks = targetBlocks;
    }

    public void breakBlocks() {
        ModConfig config = ModConfig.get();
        Set<ServerPlayer> affectedPlayers = config.affectAllPlayers
                ? new HashSet<>(server.getPlayerList().getPlayers())
                : Set.of(sourcePlayer);

        if (config.clearInventory) {
            Set<Item> targetItems = getTargetItems();
            for (ServerPlayer player : affectedPlayers) {
                Inventory inventory = player.getInventory();
                for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
                    if (targetItems.contains(inventory.getNonEquipmentItems().get(slot).getItem())) {
                        inventory.setItem(slot, ItemStack.EMPTY);
                    }
                }

                if (targetItems.contains(player.getOffhandItem().getItem())) {
                    player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                }
            }
        }

        int r = config.radius;

        // hard-coded limits of Minecraft
        int minY = -64;
        int maxY = 319;

        for (ServerPlayer player : affectedPlayers) {
            ServerLevel world = (ServerLevel) player.level();
            BlockPos playerPos = player.blockPosition();

            int minX = playerPos.getX() - r;
            int maxX = playerPos.getX() + r;
            int minZ = playerPos.getZ() - r;
            int maxZ = playerPos.getZ() + r;

            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int y = minY; y <= maxY; y++) {
                        pos.set(x, y, z);

                        BlockState state = world.getBlockState(pos);

                        if (targetBlocks.contains(state.getBlock())) {
                            // world.addBlockBreakParticles(pos, state);
                            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
    }

    private Set<Item> getTargetItems() {
        Set<Item> items = new HashSet<>();
        for (Block block : targetBlocks) {
            items.add(block.asItem());

            String blockPath = BuiltInRegistries.BLOCK.getKey(block).getPath();
            boolean isNetherOre = blockPath.startsWith("nether_");
            if (blockPath.startsWith("deepslate_")) {
                blockPath = blockPath.substring("deepslate_".length());
            } else if (isNetherOre) {
                blockPath = blockPath.substring("nether_".length());
            }

            switch (blockPath) {
                case "coal_ore" -> items.add(Items.COAL);
                case "iron_ore" -> items.add(Items.RAW_IRON);
                case "copper_ore" -> items.add(Items.RAW_COPPER);
                case "gold_ore" -> {
                    items.add(Items.RAW_GOLD);
                    if (isNetherOre) {
                        items.add(Items.GOLD_NUGGET);
                    }
                }
                case "diamond_ore" -> items.add(Items.DIAMOND);
                case "emerald_ore" -> items.add(Items.EMERALD);
                case "lapis_ore" -> items.add(Items.LAPIS_LAZULI);
                case "redstone_ore" -> items.add(Items.REDSTONE);
                case "quartz_ore" -> items.add(Items.QUARTZ);
            }
        }
        return items;
    }
}
