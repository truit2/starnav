package com.starnav.block;

import com.starnav.NavMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A daylight sundial. Its redstone output follows the local apparent sun height. */
public class SundialBlock extends Block {
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0),
        Block.box(7.0, 2.0, 7.0, 9.0, 14.0, 9.0)
    );
    private static final int UPDATE_INTERVAL = 20;

    public SundialBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(POWER);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && oldState.getBlock() != this) {
            level.scheduleTick(pos, this, UPDATE_INTERVAL);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide) level.scheduleTick(pos, this, UPDATE_INTERVAL);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int nextPower = computePower(level, pos);
        if (state.getValue(POWER) != nextPower) {
            level.setBlock(pos, state.setValue(POWER, nextPower), 3);
        }
        level.scheduleTick(pos, this, UPDATE_INTERVAL);
    }

    private static int computePower(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || !level.canSeeSky(pos.above())) return 0;
        long localTicks = NavMath.localApparentDayTime(level.getDayTime(), pos.getX());
        if (localTicks >= 12000L) return 0;
        double sunHeight = Math.sin(Math.PI * localTicks / 12000.0);
        return Mth.clamp((int) Math.round(15.0 * Math.max(0.0, sunHeight)), 0, 15);
    }

    /** Pure reading selection; no level, player, client or translation state is needed. */
    public record Reading(String key, String shadowKey, String localTime) {
        public static Reading at(long dayTime, double x, boolean hasSkyLight, boolean canSeeSky) {
            if (!hasSkyLight || !canSeeSky) {
                return new Reading("starnav.sundial.no_sun", "", "");
            }
            long localTicks = NavMath.localApparentDayTime(dayTime, x);
            if (localTicks >= 12000L) {
                return new Reading("starnav.sundial.night", "", "");
            }
            if (NavMath.isLocalApparentNoon(dayTime, x, 100L)) {
                return new Reading("starnav.sundial.local_noon", "", "");
            }
            return new Reading("starnav.sundial.reading",
                localTicks < 6000L ? "starnav.dir.w" : "starnav.dir.e", NavMath.approxTime(localTicks));
        }
    }
}
