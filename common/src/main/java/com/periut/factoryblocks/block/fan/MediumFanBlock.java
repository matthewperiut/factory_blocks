package com.periut.factoryblocks.block.fan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A 2x2 fan made of four blocks. Part 1 draws the whole model and drops the item; 2..4 are invisible.
 * Offsets for part p: sideways (p - 1) & 1 (east for north/south fans, south for east/west), up (p - 1) >> 1.
 * Part 0 is a single-block fan placed by an older version; it keeps its old shape.
 */
public class MediumFanBlock extends BaseFanBlock
{
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 4);

    public MediumFanBlock(Properties settings)
    {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    private static Direction side(BlockState state) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
    }

    private static BlockPos partPos(BlockState state, BlockPos master, int part) {
        return master.relative(side(state), (part - 1) & 1).above((part - 1) >> 1);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = super.getStateForPlacement(ctx).setValue(PART, 1);
        for (int part = 2; part <= 4; part++) {
            BlockPos pos = partPos(state, ctx.getClickedPos(), part);
            if (!ctx.getLevel().isInWorldBounds(pos) || !ctx.getLevel().getBlockState(pos).canBeReplaced(ctx)) {
                return null;
            }
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int part = 2; part <= 4; part++) {
            level.setBlock(partPos(state, pos, part), state.setValue(PART, part), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        int part = state.getValue(PART);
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
        if (partner != 0 && !(neighbour.is(this) && neighbour.getValue(PART) == partner
                && neighbour.getValue(BlockStateProperties.HORIZONTAL_FACING) == state.getValue(BlockStateProperties.HORIZONTAL_FACING))) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        int part = state.getValue(PART);
        // In creative, remove the master first so breaking another part does not drop an item.
        if (!level.isClientSide() && part > 1 && player.isCreative()) {
            BlockPos master = pos.relative(side(state).getOpposite(), (part - 1) & 1).below((part - 1) >> 1);
            if (level.getBlockState(master).is(this)) {
                level.setBlock(master, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ctx) {
        if (state.getValue(PART) != 0) {
            return Shapes.block();
        }
        return side(state) == Direction.EAST ? Shapes.box(0, 0, 0, 2, 2, 1) : Shapes.box(0, 0, 0, 1, 2, 2);
    }
}
