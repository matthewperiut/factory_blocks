package com.periut.factoryblocks.gametest;

import com.periut.factoryblocks.block.GiantTile;
import com.periut.factoryblocks.block.fan.MediumFanBlock;
import com.periut.factoryblocks.block.fan.RedstoneFanBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class FactoryGameTest {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("factory_blocks", name));
    }

    private static int items(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2))
                .stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest
    public void redstoneTurnsFansOn(GameTestHelper helper) {
        for (String name : new String[]{"fan", "fan_four", "fan_malfunction"}) {
            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, block(name));
            helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
            helper.assertTrue(helper.getBlockState(pos).getValue(RedstoneFanBlock.ON), name + " did not turn on");
            helper.setBlock(pos.east(), Blocks.AIR);
            helper.assertTrue(!helper.getBlockState(pos).getValue(RedstoneFanBlock.ON), name + " did not turn off");
        }
        helper.succeed();
    }

    private static void placeFan(GameTestHelper helper, BlockPos pos) {
        BlockState state = block("medium_fan").defaultBlockState().setValue(MediumFanBlock.PART, 1);
        BlockPos abs = helper.absolutePos(pos);
        helper.getLevel().setBlock(abs, state, Block.UPDATE_ALL);
        state.getBlock().setPlacedBy(helper.getLevel(), abs, state, null, ItemStack.EMPTY);
    }

    @GameTest(maxTicks = 100)
    public void mediumFanIsOneBlockOfFourParts(GameTestHelper helper) {
        BlockPos master = new BlockPos(1, 1, 1);
        // facing east (default): the fan spreads south and up
        BlockPos[] parts = {master, master.south(), master.above(), master.above().south()};
        for (int broken = 0; broken < 4; broken++) {
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
            placeFan(helper, master);
            for (int i = 0; i < 4; i++) {
                helper.assertTrue(helper.getBlockState(parts[i]).getValue(MediumFanBlock.PART) == i + 1, "part " + (i + 1) + " missing");
            }
            helper.getLevel().destroyBlock(helper.absolutePos(parts[broken]), true);
            for (BlockPos part : parts) {
                helper.assertTrue(helper.getBlockState(part).isAir(), "breaking part " + (broken + 1) + " left a part behind");
            }
            helper.assertTrue(items(helper) == 1, "breaking part " + (broken + 1) + " dropped " + items(helper));
        }
        helper.succeed();
    }

    @GameTest
    public void singleFanFromOlderWorldsSurvivesUpdates(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, block("medium_fan"));
        helper.setBlock(pos.above(), Blocks.STONE);
        helper.setBlock(pos.above(), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(pos).is(block("medium_fan")), "old fan removed");
        helper.succeed();
    }

    @GameTest
    public void doubleSlabDropsTwo(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockState state = block("factory_slab").defaultBlockState()
                .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE);
        helper.setBlock(pos, state);
        int count = Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos), null, null, new ItemStack(Items.IRON_PICKAXE))
                .stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == 2, "double slab dropped " + count);
        helper.succeed();
    }

    @GameTest
    public void recipesAndTilesAreConsistent(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        for (String name : new String[]{"stonecutting/hex", "stonecutting/hex_stairs", "crafting/hex_slab", "factory"}) {
            helper.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE,
                    Identifier.fromNamespaceAndPath("factory_blocks", name))).isPresent(), "recipe missing: " + name);
        }
        // Each face shows all nine tiles over any 3x3x3 volume, including across coordinate zero.
        for (Direction face : Direction.values()) {
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (int a = -2; a <= 0; a++) {
                for (int b = -1; b <= 1; b++) {
                    int x = face.getAxis() == Direction.Axis.X ? 5 : a;
                    int z = face.getAxis() == Direction.Axis.X ? a : face.getAxis() == Direction.Axis.Z ? 5 : b;
                    int y = face.getAxis() == Direction.Axis.Y ? 5 : b;
                    seen.add(GiantTile.index(face, x, y, z));
                }
            }
            helper.assertTrue(seen.size() == 9, face + " shows only " + seen);
        }
        helper.succeed();
    }
}
