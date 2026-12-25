package com.periut.factoryblocks.block.fan;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

/**
 * A 2x2 fan made of four blocks. Part 1 draws the whole model and drops the item; 2..4 are invisible.
 * Offsets for part p: sideways (p - 1) & 1 (east for north/south fans, south for east/west), up (p - 1) >> 1.
 * Part 0 is a single-block fan placed by an older version; it keeps its old shape.
 */
public class MediumFanBlock extends BaseFanBlock
{
    public static final IntProperty PART = IntProperty.of("part", 0, 4);

    public MediumFanBlock(Settings settings)
    {
        super(settings);
        setDefaultState(getDefaultState().with(PART, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PART);
    }

    private static Direction side(BlockState state) {
        return state.get(Properties.HORIZONTAL_FACING).getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
    }

    private static BlockPos partPos(BlockState state, BlockPos master, int part) {
        return master.offset(side(state), (part - 1) & 1).up((part - 1) >> 1);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = super.getPlacementState(ctx).with(PART, 1);
        for (int part = 2; part <= 4; part++) {
            BlockPos pos = partPos(state, ctx.getBlockPos(), part);
            if (!ctx.getWorld().isInBuildLimit(pos) || !ctx.getWorld().getBlockState(pos).canReplace(ctx)) {
                return null;
            }
        }
        return state;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int part = 2; part <= 4; part++) {
            world.setBlockState(partPos(state, pos, part), state.with(PART, part), Block.NOTIFY_ALL);
        }
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, Random random) {
        int part = state.get(PART);
        if (part == 0) {
            return state;
        }
        int sideways = (part - 1) & 1;
        int up = (part - 1) >> 1;
        int partner = 0;
        if (direction == (sideways == 0 ? side(state) : side(state).getOpposite())) {
            partner = (part - 1 ^ 1) + 1;
        } else if (direction == (up == 0 ? Direction.UP : Direction.DOWN)) {
            partner = (part - 1 ^ 2) + 1;
        }
        if (partner != 0 && !(neighbor.isOf(this) && neighbor.get(PART) == partner
                && neighbor.get(Properties.HORIZONTAL_FACING) == state.get(Properties.HORIZONTAL_FACING))) {
            return Blocks.AIR.getDefaultState();
        }
        return state;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        int part = state.get(PART);
        // In creative, remove the master first so breaking another part does not drop an item.
        if (!world.isClient() && part > 1 && player.isCreative()) {
            BlockPos master = pos.offset(side(state).getOpposite(), (part - 1) & 1).down((part - 1) >> 1);
            if (world.getBlockState(master).isOf(this)) {
                world.setBlockState(master, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView view, BlockPos pos, ShapeContext ctx) {
        if (state.get(PART) != 0) {
            return VoxelShapes.fullCube();
        }
        return side(state) == Direction.EAST ? VoxelShapes.cuboid(0, 0, 0, 2, 2, 1) : VoxelShapes.cuboid(0, 0, 0, 1, 2, 2);
    }
}
