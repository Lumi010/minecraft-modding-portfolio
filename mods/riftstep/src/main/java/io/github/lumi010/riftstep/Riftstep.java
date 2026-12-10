package io.github.lumi010.riftstep;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.slf4j.LoggerFactory;

public final class Riftstep implements ModInitializer {
    @Override
    public void onInitialize() {
        var key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("riftstep", "rift_shard"));
        var settings = new Item.Properties().setId(key).stacksTo(1);
        Registry.register(BuiltInRegistries.ITEM, key, new RiftShardItem(settings));
        LoggerFactory.getLogger("riftstep").info("Riftstep loaded");
    }
}
