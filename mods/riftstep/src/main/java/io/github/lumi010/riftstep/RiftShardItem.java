package io.github.lumi010.riftstep;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

final class RiftShardItem extends Item {
    private static final int COOLDOWN_TICKS = 60;

    RiftShardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack shard = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(shard) || player.isPassenger() || player.isSpectator()) {
            return InteractionResult.FAIL;
        }

        Vec3 start = player.position();
        Vec3 landing = LandingSearch.find(serverPlayer);
        if (landing == null) {
            serverPlayer.sendSystemMessage(Component.translatable("message.riftstep.no_landing"), true);
            return InteractionResult.FAIL;
        }

        ServerLevel world = serverPlayer.level();
        boolean moved = serverPlayer.teleportTo(world, landing.x, landing.y, landing.z, Set.of(),
                player.getYRot(), player.getXRot(), true);
        if (!moved) {
            return InteractionResult.FAIL;
        }

        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.getCooldowns().addCooldown(shard, COOLDOWN_TICKS);
        playEffects(world, start, landing);
        return InteractionResult.SUCCESS;
    }

    private static void playEffects(ServerLevel world, Vec3 start, Vec3 landing) {
        int points = Math.max(1, (int) Math.ceil(start.distanceTo(landing) * 2));
        for (int i = 0; i <= points; i++) {
            Vec3 point = start.lerp(landing, i / (double) points).add(0, 0.8, 0);
            world.sendParticles(ParticleTypes.SCULK_SOUL, point.x, point.y, point.z, 3, 0.14, 0.24, 0.14, 0.04);
        }
        world.sendParticles(ParticleTypes.REVERSE_PORTAL, start.x, start.y + 0.9, start.z,
                22, 0.25, 0.45, 0.25, 0.1);
        world.sendParticles(ParticleTypes.END_ROD, landing.x, landing.y + 0.8, landing.z,
                18, 0.28, 0.35, 0.28, 0.08);
        world.playSound(null, start.x, start.y, start.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 0.65F, 1.45F);
    }
}
