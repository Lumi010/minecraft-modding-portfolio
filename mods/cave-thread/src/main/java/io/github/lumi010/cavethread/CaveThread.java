package io.github.lumi010.cavethread;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CaveThread implements ModInitializer {
    private static final DustParticleOptions THREAD = new DustParticleOptions(0x35EACE, 1.3f);
    private static final DustParticleOptions OLDEST = new DustParticleOptions(0xFFBF63, 1.6f);
    private final Map<UUID, Trail> trails = new HashMap<>();

    @Override
    public void onInitialize() {
        var key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("cavethread", "thread_lantern"));
        Registry.register(BuiltInRegistries.ITEM, key, new ThreadLantern(new Item.Properties().setId(key).stacksTo(1)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> trails.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> trails.clear());
        LoggerFactory.getLogger("cavethread").info("Cave Thread loaded");
    }

    private final class ThreadLantern extends Item {
        private ThreadLantern(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer user)) {
                return InteractionResult.SUCCESS;
            }
            var stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack) || player.isSpectator()) {
                return InteractionResult.FAIL;
            }
            Trail trail = trails.get(user.getUUID());
            var position = new Breadcrumbs.Point(user.getX(), user.getY(), user.getZ());
            if (player.isShiftKeyDown()) {
                if (trail == null || !trail.dimension().equals(level.dimension())) {
                    message(user, "cavethread.no_trail");
                    return InteractionResult.FAIL;
                }
                var points = trail.points().nearby(position);
                for (int i = 0; i < points.size(); i++) {
                    var point = points.get(i);
                    user.level().sendParticles(user, i == 0 ? OLDEST : THREAD, false, false,
                            point.x(), point.y() + 0.55, point.z(), 14, 0.18, 0.28, 0.18, 0);
                }
                message(user, "cavethread.pulse", points.size());
                player.getCooldowns().addCooldown(stack, 25);
                return InteractionResult.SUCCESS;
            }

            if (trail == null || !trail.dimension().equals(level.dimension())) {
                trail = new Trail(level.dimension(), new Breadcrumbs());
                trails.put(user.getUUID(), trail);
            }
            if (!trail.points().mark(position)) {
                message(user, "cavethread.spacing");
                return InteractionResult.FAIL;
            }
            user.level().playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.4f);
            message(user, "cavethread.mark", trail.points().size());
            player.getCooldowns().addCooldown(stack, 10);
            return InteractionResult.SUCCESS;
        }
    }

    private static void message(ServerPlayer player, String key, Object... arguments) {
        player.sendSystemMessage(Component.translatable(key, arguments), true);
    }

    private record Trail(ResourceKey<Level> dimension, Breadcrumbs points) {}
}
