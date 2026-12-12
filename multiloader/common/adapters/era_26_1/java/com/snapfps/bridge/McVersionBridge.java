package com.snapfps.bridge;

import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mojmap / NeoForge 26.1 / 26.1.1 / 26.1.2 bridge isolating MC version-specific block, entity,
 * and particle checks from the pure-Java core engines.
 */
public final class McVersionBridge {
    private McVersionBridge() {}

    public static boolean isOpaqueFullCube(BlockGetter level, BlockPos pos, BlockState state) {
        return state.isSolidRender() && state.canOcclude();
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
        return block instanceof TransparentBlock
                || block instanceof StainedGlassBlock
                || block instanceof TintedGlassBlock
                || block instanceof IronBarsBlock
                || block instanceof LeavesBlock
                || block instanceof FenceBlock
                || block instanceof FenceGateBlock
                || block instanceof WallBlock;
    }

    public static boolean isWhitelistedBlockEntity(BlockEntity be, SnapFpsConfig cfg) {
        if (be instanceof BeaconBlockEntity
                || be instanceof TheEndPortalBlockEntity
                || be instanceof TheEndGatewayBlockEntity
                || be instanceof ConduitBlockEntity
                || be instanceof EnchantingTableBlockEntity
                || be instanceof SpawnerBlockEntity
                || be instanceof TrialSpawnerBlockEntity) {
            return true;
        }
        if (cfg.keepImportantGlowingBlockEntities && be.getLevel() != null) {
            BlockState state = be.getBlockState();
            if (state != null && state.getLightEmission() >= 8) {
                return true;
            }
        }
        return false;
    }

    public static boolean isStaticDecorativeEntity(Entity entity) {
        return entity instanceof ItemFrame
                || entity instanceof ArmorStand
                || entity instanceof Painting;
    }

    public static boolean isSmallOcclusionCullableEntity(Entity entity) {
        return entity instanceof ItemEntity
                || entity instanceof Projectile
                || entity instanceof AbstractBoat
                || entity instanceof AbstractMinecart
                || entity instanceof ExperienceOrb
                || entity instanceof FallingBlockEntity
                || entity instanceof ItemFrame
                || entity instanceof ArmorStand;
    }

    public static boolean isHostileMob(Entity entity) {
        return entity instanceof Monster
                || entity.getType().getCategory() == MobCategory.MONSTER;
    }

    public static boolean isMobOcclusionCullable(Entity entity) {
        return entity instanceof LivingEntity && !entity.hasCustomName();
    }

    public static int itemIdentityHash(ItemEntity itemEntity) {
        return System.identityHashCode(itemEntity.getItem().getItem());
    }

    public static ParticlePriority classifyParticle(ParticleOptions effect) {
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
                || type == ParticleTypes.GLOW
                || type == ParticleTypes.ELECTRIC_SPARK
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
                || type == ParticleTypes.SMALL_FLAME
                || type == ParticleTypes.SOUL_FIRE_FLAME
                || type == ParticleTypes.SPLASH
                || type == ParticleTypes.RAIN
                || type == ParticleTypes.DRIPPING_WATER
                || type == ParticleTypes.FALLING_WATER
                || type == ParticleTypes.DRIPPING_LAVA
                || type == ParticleTypes.FALLING_LAVA
                || type == ParticleTypes.ASH
                || type == ParticleTypes.WHITE_ASH
                || type == ParticleTypes.CHERRY_LEAVES
                || type == ParticleTypes.CLOUD
                || type == ParticleTypes.POOF
                || type == ParticleTypes.SPORE_BLOSSOM_AIR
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
