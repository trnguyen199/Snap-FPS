package com.snapfps.bridge;

import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StainedGlassBlock;
import net.minecraft.block.TintedGlassBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ConduitBlockEntity;
import net.minecraft.block.entity.EnchantingTableBlockEntity;
import net.minecraft.block.entity.EndGatewayBlockEntity;
import net.minecraft.block.entity.EndPortalBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.biome.ColorResolver;

/**
 * Isolates Minecraft-version-specific class names, tags, and method signatures behind
 * clean static helpers. When porting SnapFPS to another MC version (1.16.5, 1.19.2,
 * 1.20.1, 1.21.4), almost all version differences live only in this file and the mixins.
 */
public final class McVersionBridge {
    private McVersionBridge() {}

    /**
     * [MC-PORT] 1.21.1: state.isOpaqueFullCube(world, pos)
     *           1.21.2+: state.isOpaqueFullCube()
     */
    public static boolean isOpaqueFullCube(BlockView world, BlockPos pos, BlockState state) {
        return state.isOpaqueFullCube(world, pos);
    }

    /**
     * Safety check for raycast occlusion: if the sightline passes through glass, water/fluids,
     * leaves, fences, walls, or panes, abort occlusion culling so entities behind windows
     * or foliage never disappear.
     */
    public static boolean isSeeThroughSafetyBlock(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (!state.getFluidState().isEmpty()) {
            return true;
        }
        if (state.isIn(BlockTags.IMPERMEABLE)
                || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.FENCES)
                || state.isIn(BlockTags.FENCE_GATES)
                || state.isIn(BlockTags.WALLS)) {
            return true;
        }
        Block block = state.getBlock();
        return block instanceof TransparentBlock
                || block instanceof StainedGlassBlock
                || block instanceof TintedGlassBlock
                || block instanceof PaneBlock
                || block instanceof LeavesBlock
                || block instanceof FenceBlock
                || block instanceof FenceGateBlock
                || block instanceof WallBlock;
    }

    /**
     * Whitelist for BlockEntities that must NEVER be hidden by distance/frustum/occlusion culling
     * (Beacon beams, End Portals/Gateways, Conduits, Spawners, and bright light-emitting blocks).
     */
    public static boolean isWhitelistedBlockEntity(BlockEntity be, SnapFpsConfig cfg) {
        if (be instanceof BeaconBlockEntity
                || be instanceof EndPortalBlockEntity
                || be instanceof EndGatewayBlockEntity
                || be instanceof ConduitBlockEntity
                || be instanceof EnchantingTableBlockEntity
                || be instanceof MobSpawnerBlockEntity
                || be instanceof TrialSpawnerBlockEntity) {
            return true;
        }
        if (cfg.keepImportantGlowingBlockEntities && be.getWorld() != null) {
            BlockState state = be.getCachedState();
            if (state != null && state.getLuminance() >= 8) {
                return true;
            }
        }
        return false;
    }

    /**
     * Static decorative entities that behave like static BlockEntities (item frames, armor stands, paintings).
     */
    public static boolean isStaticDecorativeEntity(Entity entity) {
        return entity instanceof ItemFrameEntity
                || entity instanceof ArmorStandEntity
                || entity instanceof PaintingEntity;
    }

    /**
     * Small or static entities eligible for light raycast occlusion culling when hidden behind thick walls.
     */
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

    /**
     * Safety check: hostile mobs within 16 blocks must never be hidden by occlusion culling.
     */
    public static boolean isHostileMob(Entity entity) {
        return entity instanceof HostileEntity
                || entity.getType().getSpawnGroup() == SpawnGroup.MONSTER;
    }

    /**
     * SnapFPS v2: Allows raycast wall-occlusion culling for passive/farm mobs and distant
     * hostile mobs behind thick walls while keeping custom-named pets/bosses safe.
     */
    public static boolean isMobOcclusionCullable(Entity entity) {
        return entity instanceof LivingEntity && !entity.hasCustomName();
    }

    public static int itemIdentityHash(ItemEntity itemEntity) {
        return System.identityHashCode(itemEntity.getStack().getItem());
    }

    /**
     * Classifies particles into PRIORITY (crit, potion, quest/guide markers),
     * AMBIENT_REDUCIBLE (smoke, splash, flame, rain, ash), or STANDARD.
     */
    public static ParticlePriority classifyParticle(ParticleEffect effect) {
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
        if (resolver == BiomeColors.GRASS_COLOR) {
            return 1;
        }
        if (resolver == BiomeColors.FOLIAGE_COLOR) {
            return 2;
        }
        if (resolver == BiomeColors.WATER_COLOR) {
            return 3;
        }
        return 10 + (System.identityHashCode(resolver) & 0x7F);
    }
}
