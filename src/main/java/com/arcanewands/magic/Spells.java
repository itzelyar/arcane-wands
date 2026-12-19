package com.arcanewands.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** All the spells. Each returns true if it was cast (so mana is only spent when something happens). */
public final class Spells {
    private Spells() {}

    // ------------------------------------------------------------------ attack

    /** Fire Wand: shoots a fireball that burns mobs and sets fire where it lands. */
    public static boolean fireball(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        SmallFireball fireball = new SmallFireball(level, player, look);
        fireball.setPos(player.getX() + look.x * 0.8, player.getEyeY() - 0.1, player.getZ() + look.z * 0.8);
        level.addFreshEntity(fireball);
        sound(level, player, SoundEvents.BLAZE_SHOOT, 1.0F);
        return true;
    }

    /** Frost Wand: a blast of cold in front of you. Damages, slows and freezes every mob in the cone. */
    public static boolean frostCone(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = 8.0;
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (e == player || !e.isAlive()) return false;
            Vec3 toTarget = e.getBoundingBox().getCenter().subtract(eye);
            return toTarget.length() <= range && toTarget.normalize().dot(look) > 0.8;
        });
        DamageSource source = level.damageSources().indirectMagic(player, player);
        for (LivingEntity target : targets) {
            target.hurt(source, 6.0F);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2));
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 200));
        }
        for (double d = 1.0; d <= range; d += 0.5) {
            Vec3 p = eye.add(look.scale(d));
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y - 0.2, p.z, 3, d * 0.08, d * 0.08, d * 0.08, 0.02);
        }
        sound(level, player, SoundEvents.GLASS_BREAK, 1.6F);
        return true;
    }

    /** Lightning Wand: calls down a lightning bolt where you look (up to 40 blocks away). */
    public static boolean lightning(ServerLevel level, Player player) {
        HitResult hit = player.pick(40.0, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return false; // nothing in range
        }
        BlockPos pos = blockHit.getBlockPos().above();
        LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
        bolt.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (player instanceof ServerPlayer serverPlayer) {
            bolt.setCause(serverPlayer);
        }
        level.addFreshEntity(bolt);
        return true;
    }

    // ------------------------------------------------------------------ healing / buffs

    /** Healing Wand: heals 3 hearts and gives a few seconds of Regeneration. */
    public static boolean heal(ServerLevel level, Player player) {
        player.heal(6.0F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        particles(level, player, ParticleTypes.HEART, 8);
        sound(level, player, SoundEvents.PLAYER_LEVELUP, 1.8F);
        return true;
    }

    /** Guardian Wand: a magic shield. Resistance II for 10 seconds and 2 extra golden hearts. */
    public static boolean guardian(ServerLevel level, Player player) {
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 0));
        particles(level, player, ParticleTypes.ENCHANT, 40);
        sound(level, player, SoundEvents.BEACON_POWER_SELECT, 1.2F);
        return true;
    }

    // ------------------------------------------------------------------ movement

    /** Blink Wand: teleports you up to 16 blocks where you look. */
    public static boolean blink(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        HitResult hit = player.pick(16.0, 0.0F, false);
        BlockPos target;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            target = blockHit.getBlockPos().relative(blockHit.getDirection());
        } else {
            target = BlockPos.containing(player.getEyePosition().add(look.scale(16.0)));
        }
        // Find a spot with room for the player (feet + head), trying a bit higher if needed
        BlockPos spot = null;
        for (int up = 0; up <= 2 && spot == null; up++) {
            BlockPos feet = target.above(up);
            if (isFree(level, feet) && isFree(level, feet.above())) {
                spot = feet;
            }
        }
        if (spot == null) {
            return false;
        }
        particles(level, player, ParticleTypes.PORTAL, 30);
        sound(level, player, SoundEvents.ENDERMAN_TELEPORT, 1.0F);
        player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        player.resetFallDistance();
        particles(level, player, ParticleTypes.PORTAL, 30);
        sound(level, player, SoundEvents.ENDERMAN_TELEPORT, 1.2F);
        return true;
    }

    /** Wind Wand: launches you forward on a gust of wind, with Slow Falling to land safely. */
    public static boolean windDash(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.6, Math.max(look.y * 1.2, 0.5), look.z * 1.6);
        player.hurtMarked = true; // send the new speed to the player's client
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0));
        particles(level, player, ParticleTypes.CLOUD, 20);
        sound(level, player, SoundEvents.ENDER_DRAGON_FLAP, 1.4F);
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void particles(ServerLevel level, Player player, ParticleOptions type, int count) {
        level.sendParticles(type, player.getX(), player.getY() + 1.0, player.getZ(), count, 0.4, 0.6, 0.4, 0.1);
    }

    private static void sound(ServerLevel level, Player player, SoundEvent sound, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
