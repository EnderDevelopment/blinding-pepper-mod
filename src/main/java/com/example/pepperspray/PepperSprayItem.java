package com.example.pepperspray;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Pepper spray item. Right-click releases a gas cloud in front of the player:
 * everyone nearby gets blindness for 2 minutes plus nausea and slowness.
 */
public class PepperSprayItem extends Item {

    private static final double RANGE = 5.0D;
    private static final int BLINDNESS_TICKS = 20 * 60 * 2; // 2 minutes

    public PepperSprayItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 center = eye.add(look.scale(2.0D));
            AABB box = new AABB(center.add(-RANGE / 2, -1.5, -RANGE / 2),
                    center.add(RANGE / 2, 1.5, RANGE / 2));

            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != player && e.isAlive());

            for (LivingEntity target : targets) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_TICKS, 0));
                target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 20 * 20, 0));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 15, 1));
            }

            // Gas cloud particles along the look direction
            for (int i = 0; i < 60; i++) {
                double t = level.random.nextDouble() * 4.0D;
                Vec3 spread = new Vec3(
                        (level.random.nextDouble() - 0.5) * 1.6D,
                        (level.random.nextDouble() - 0.2) * 1.0D,
                        (level.random.nextDouble() - 0.5) * 1.6D);
                Vec3 pos = eye.add(look.scale(t)).add(spread);
                serverLevel.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z,
                        1, 0.05D, 0.05D, 0.05D, 0.01D);
            }

            serverLevel.playSound(null, BlockPos.containing(eye),
                    SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.4F);

            player.getCooldowns().addCooldown(this, 40);
            player.swing(hand, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
