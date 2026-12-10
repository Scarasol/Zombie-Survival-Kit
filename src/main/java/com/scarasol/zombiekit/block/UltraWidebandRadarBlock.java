package com.scarasol.zombiekit.block;

import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.block.entity.UltraWidebandRadarBlockEntity;
import com.scarasol.zombiekit.init.ZombieKitBlockEntities;
import com.scarasol.zombiekit.entity.mechanics.Mechanics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.*;
import java.util.stream.Collectors;

public class UltraWidebandRadarBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = DirectionalBlock.FACING;
    public static final BooleanProperty RADAR_OPEN = BooleanProperty.create("radar_open");
    public static final IntegerProperty RADAR_ELE = IntegerProperty.create("radar_ele", 1, 5);

    public UltraWidebandRadarBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RADAR_OPEN, false).setValue(RADAR_ELE, 5));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UltraWidebandRadarBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, (BlockEntityType<UltraWidebandRadarBlockEntity>) ZombieKitBlockEntities.ULTRA_WIDEBAND_RADAR.get(), UltraWidebandRadarBlockEntity::serverTick);
    }

    @Override
    public void appendHoverText(ItemStack itemstack, BlockGetter world, List<Component> list, TooltipFlag flag) {
        super.appendHoverText(itemstack, world, list, flag);
        list.add(Component.translatable("block.zombiekit.uwr.description_1"));
        list.add(Component.translatable("block.zombiekit.uwr.description_2"));
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        builder.add(RADAR_OPEN);
        builder.add(RADAR_ELE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> dropsOriginal = super.getDrops(state, builder);
        if (!dropsOriginal.isEmpty())
            return dropsOriginal;
        return Collections.singletonList(new ItemStack(this, 1));
    }

    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock() && world.getBlockEntity(pos) instanceof UltraWidebandRadarBlockEntity blockEntity)
            blockEntity.popBattery();
        super.onRemove(state, world, pos, newState, moving);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            default -> box(2, 2, 0, 14, 14, 6);
            case NORTH -> box(2, 2, 10, 14, 14, 16);
            case EAST -> box(0, 2, 2, 6, 14, 14);
            case WEST -> box(10, 2, 2, 16, 14, 14);
            case UP -> box(2, 0, 2, 14, 6, 14);
            case DOWN -> box(2, 10, 2, 14, 16, 14);
        };
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
        return 0;
    }

    public void highLightEntity(BlockState blockState, ServerLevel world, BlockPos pos) {
        BlockPos blockPos;
        int range = CommonConfig.RADAR_RANGE.get();
        switch (blockState.getValue(FACING)) {
            case UP -> blockPos = pos.below(range / 2);
            case WEST -> blockPos = pos.east(range / 2);
            case EAST -> blockPos = pos.west(range / 2);
            case NORTH -> blockPos = pos.south(range / 2);
            case SOUTH -> blockPos = pos.north(range / 2);
            default -> blockPos = pos.above(range / 2);
        }
        Vec3 _center = new Vec3(blockPos.getX(), blockPos.getY(), blockPos.getZ());
        List<LivingEntity> entFound = world.getEntitiesOfClass(LivingEntity.class, new AABB(_center, _center).inflate(range), e -> true).stream().sorted(Comparator.comparingDouble(_entcnd -> _entcnd.distanceToSqr(_center))).collect(Collectors.toList());
        for (LivingEntity entityIterator : entFound) {
            if (entityIterator instanceof ArmorStand || entityIterator instanceof Mechanics)
                continue;
            switch (blockState.getValue(FACING)) {
                case WEST, EAST -> {
                    if (Math.abs(entityIterator.getY() - blockPos.getY()) > 8 || Math.abs(entityIterator.getZ() - blockPos.getZ()) > 8)
                        continue;
                }
                case NORTH, SOUTH -> {
                    if (Math.abs(entityIterator.getY() - blockPos.getY()) > 8 || Math.abs(entityIterator.getX() - blockPos.getX()) > 8)
                        continue;
                }
                default -> {
                    if (Math.abs(entityIterator.getZ() - blockPos.getZ()) > 8 || Math.abs(entityIterator.getX() - blockPos.getX()) > 8)
                        continue;
                }
            }
            entityIterator.addEffect(new MobEffectInstance(MobEffects.GLOWING, 70, 0, false, false));
        }
    }

    @Override
    public InteractionResult use(BlockState blockState, Level world, BlockPos pos, Player entity, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        if (world.getBlockEntity(pos) instanceof UltraWidebandRadarBlockEntity blockEntity) {
            if (!world.isClientSide) {
                if (!blockEntity.interactBattery(entity))
                    blockEntity.toggle();
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public int updateEle(int power){
        if (power <= 1){
            return 5;
        }else if (power < 26){
            return 4;
        }else if (power < 51){
            return 3;
        }else if (power < 76){
            return 2;
        }else{
            return 1;
        }
    }
}
