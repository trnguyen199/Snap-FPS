package com.snapfps.bridge;

import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BreakableBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.GlassBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StainedGlassBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.item.FallingBlockEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.item.ItemFrameEntity;
import net.minecraft.entity.item.PaintingEntity;
import net.minecraft.entity.item.minecart.AbstractMinecartEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particles.IParticleData;
import net.minecraft.particles.ParticleType;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.tileentity.BeaconTileEntity;
import net.minecraft.tileentity.ConduitTileEntity;
import net.minecraft.tileentity.EnchantingTableTileEntity;
import net.minecraft.tileentity.EndGatewayTileEntity;
import net.minecraft.tileentity.EndPortalTileEntity;
import net.minecraft.tileentity.MobSpawnerTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.biome.BiomeColors;
import net.minecraft.world.level.ColorResolver;

/**
 * Mojmap / Forge 1.16.5 bridge isolating MC version-specific block, entity,
 * and particle checks from the pure-Java core engines.
 */
public final class McVersionBridge {
    private McVersionBridge() {}

    public static boolean isOpaqueFullCube(IBlockReader level, BlockPos pos, BlockState state) {
        return state.isSolidRender(level, pos);
    }

    public static boolean isSeeThroughSafetyBlock(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (!state.getFluidState().isEmpty()) {
            return true;
        }
        if (state.is(BlockTags.IMPERMEABLE)
                || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.FENCES)
                || state.is(BlockTags.FENCE_GATES)
                || state.is(BlockTags.WALLS)) {
            return true;
        }
        Block block = state.getBlock();
        return block instanceof BreakableBlock
                || block instanceof GlassBlock
                || block instanceof StainedGlassBlock
                || block instanceof PaneBlock
                || block instanceof LeavesBlock
                || block instanceof FenceBlock
                || block instanceof FenceGateBlock
                || block instanceof WallBlock;
    }

    public static boolean isWhitelistedBlockEntity(TileEntity be, SnapFpsConfig cfg) {
        if (be instanceof BeaconTileEntity
                || be instanceof EndPortalTileEntity
                || be instanceof EndGatewayTileEntity
                || be instanceof ConduitTileEntity
                || be instanceof EnchantingTableTileEntity
                || be instanceof MobSpawnerTileEntity) {
            return true;
        }
        if (cfg.keepImportantGlowingBlockEntities && be.getLevel() != null) {
            BlockState state = be.getBlockState();
            if (state != null && state.getLightValue(be.getLevel(), be.getBlockPos()) >= 8) {
                return true;
            }
        }
        return false;
    }

    public static boolean isStaticDecorativeEntity(Entity entity) {
        return entity instanceof ItemFrameEntity
                || entity instanceof ArmorStandEntity
                || entity instanceof PaintingEntity;
    }

    public static boolean isSmallOcclusionCullableEntity(Entity entity) {
        return entity instanceof ItemEntity
                || entity instanceof ProjectileEntity
                || entity instanceof BoatEntity
                || entity instanceof AbstractMinecartEntity
                || entity instanceof ExperienceOrbEntity
                || entity instanceof FallingBlockEntity
                || entity instanceof ItemFrameEntity
                || entity instanceof ArmorStandEntity;
    }

    public static boolean isHostileMob(Entity entity) {
        return entity instanceof MonsterEntity
                || entity.getType().getCategory() == EntityClassification.MONSTER;
    }

    public static boolean isMobOcclusionCullable(Entity entity) {
        return entity instanceof LivingEntity
                && !(entity instanceof EnderDragonEntity)
                && !(entity instanceof WitherEntity)
                && !entity.hasCustomName();
    }

    public static int itemIdentityHash(ItemEntity itemEntity) {
        return System.identityHashCode(itemEntity.getItem().getItem());
    }

    public static ParticlePriority classifyParticle(IParticleData effect) {
        ParticleType<?> type = effect.getType();
        if (type == ParticleTypes.CRIT
                || type == ParticleTypes.ENCHANTED_HIT
                || type == ParticleTypes.EFFECT
                || type == ParticleTypes.ENTITY_EFFECT
                || type == ParticleTypes.INSTANT_EFFECT
                || type == ParticleTypes.WITCH
                || type == ParticleTypes.HEART
                || type == ParticleTypes.HAPPY_VILLAGER
                || type == ParticleTypes.ANGRY_VILLAGER
                || type == ParticleTypes.END_ROD
                || type == ParticleTypes.TOTEM_OF_UNDYING
                || type == ParticleTypes.DAMAGE_INDICATOR
                || type == ParticleTypes.SWEEP_ATTACK) {
            return ParticlePriority.PRIORITY;
        }
        if (type == ParticleTypes.SMOKE
                || type == ParticleTypes.LARGE_SMOKE
                || type == ParticleTypes.CAMPFIRE_COSY_SMOKE
                || type == ParticleTypes.CAMPFIRE_SIGNAL_SMOKE
                || type == ParticleTypes.FLAME
                || type == ParticleTypes.SOUL_FIRE_FLAME
                || type == ParticleTypes.SPLASH
                || type == ParticleTypes.RAIN
                || type == ParticleTypes.DRIPPING_WATER
                || type == ParticleTypes.FALLING_WATER
                || type == ParticleTypes.DRIPPING_LAVA
                || type == ParticleTypes.FALLING_LAVA
                || type == ParticleTypes.ASH
                || type == ParticleTypes.WHITE_ASH
                || type == ParticleTypes.CLOUD
                || type == ParticleTypes.POOF
                || type == ParticleTypes.UNDERWATER
                || type == ParticleTypes.BUBBLE) {
            return ParticlePriority.AMBIENT_REDUCIBLE;
        }
        return ParticlePriority.STANDARD;
    }

    public static int getResolverKind(ColorResolver resolver) {
        if (resolver == BiomeColors.GRASS_COLOR_RESOLVER) {
            return 1;
        }
        if (resolver == BiomeColors.FOLIAGE_COLOR_RESOLVER) {
            return 2;
        }
        if (resolver == BiomeColors.WATER_COLOR_RESOLVER) {
            return 3;
        }
        return 10 + (System.identityHashCode(resolver) & 0x7F);
    }
}
