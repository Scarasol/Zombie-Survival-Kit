package com.scarasol.zombiekit.block;

import com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity;
import com.scarasol.zombiekit.init.ZombieKitBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class ElectrolyzerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty SECONDARY = BooleanProperty.create("secondary");
    public static final BooleanProperty RUNNING = GeneratorBlock.RUNNING;

    private static final VoxelShape NORTH_SHAPE = box(0, 0, 2, 16, 16, 15);
    private static final VoxelShape SOUTH_SHAPE = box(0, 0, 1, 16, 16, 14);
    private static final VoxelShape EAST_SHAPE = box(1, 0, 0, 14, 16, 16);
    private static final VoxelShape WEST_SHAPE = box(2, 0, 0, 15, 16, 16);

    public ElectrolyzerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(SECONDARY, false).setValue(RUNNING, false));
    }

    public static Direction extensionDirection(BlockState state) {
        return state.getValue(FACING).getClockWise();
    }

    private static BlockPos otherPos(BlockPos pos, BlockState state) {
        Direction direction = extensionDirection(state);
        return pos.relative(state.getValue(SECONDARY) ? direction.getOpposite() : direction);
    }

    private static boolean isPartner(BlockState state, BlockState other) {
        return other.is(state.getBlock()) && other.getValue(FACING) == state.getValue(FACING)
                && other.getValue(SECONDARY) != state.getValue(SECONDARY);
    }

    public static boolean hasPartner(Level level, BlockPos pos, BlockState state) {
        BlockPos partner = otherPos(pos, state);
        return level.hasChunkAt(partner) && isPartner(state, level.getBlockState(partner));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SECONDARY, RUNNING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos extension = context.getClickedPos().relative(facing.getClockWise());
        return level.getWorldBorder().isWithinBounds(extension)
                && level.getBlockState(extension).canBeReplaced(BlockPlaceContext.at(context, extension, facing))
                ? defaultBlockState().setValue(FACING, facing) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide)
            level.setBlock(otherPos(pos, state), state.setValue(SECONDARY, true), UPDATE_ALL);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockPos primary = state.getValue(SECONDARY) ? otherPos(pos, state) : pos;
        if (hasPartner(level, pos, state) && level.getBlockEntity(primary) instanceof ElectrolyzerBlockEntity furnace) {
            if (player instanceof ServerPlayer serverPlayer)
                NetworkHooks.openScreen(serverPlayer, furnace, primary);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!replacement.is(this) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof ElectrolyzerBlockEntity furnace)
                furnace.dropContents();
            BlockPos partner = otherPos(pos, state);
            if (isPartner(state, level.getBlockState(partner)))
                level.setBlock(partner, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(extensionDirection(state)).getCounterClockWise());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SECONDARY) ? null : new ElectrolyzerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ZombieKitBlockEntities.ELECTROLYZER.get(),
                ElectrolyzerBlockEntity::serverTick);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(SECONDARY) ? RenderShape.INVISIBLE : RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH_SHAPE;
            case SOUTH -> SOUTH_SHAPE;
            case EAST -> EAST_SHAPE;
            default -> WEST_SHAPE;
        };
    }
}
