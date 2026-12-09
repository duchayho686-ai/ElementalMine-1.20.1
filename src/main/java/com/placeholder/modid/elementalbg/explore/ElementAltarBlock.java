package com.placeholder.modid.elementalbg.explore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * 0.19.0: Element Altar, the heart of a temple. Right click wakes the temple's Elemental Guardian (once per day).
 * Unbreakable in survival so temples stay usable; drops nothing.
 */
public class ElementAltarBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            box(1, 0, 1, 15, 4, 15), box(3, 4, 3, 13, 12, 13), box(1, 12, 1, 15, 16, 15));

    public ElementAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AltarBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof AltarBlockEntity altar) {
            altar.activate(server, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
            return;
        }
        int c = altar.getElement().getPrimaryColor();
        Vector3f rgb = new Vector3f(((c >> 16) & 255) / 255.0F, ((c >> 8) & 255) / 255.0F, (c & 255) / 255.0F);
        for (int i = 0; i < 2; i++) {
            level.addParticle(new DustParticleOptions(rgb, 1.2F), pos.getX() + 0.2D + random.nextDouble() * 0.6D,
                    pos.getY() + 1.05D, pos.getZ() + 0.2D + random.nextDouble() * 0.6D, 0.0D, 0.04D, 0.0D);
        }
    }
}
