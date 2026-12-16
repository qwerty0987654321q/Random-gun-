package com.example.gundrops;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class GunDrops implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("taczgundrops");

    static class Config {
        double chance = 0.02;            // 0.02 = 2%
        List<String> blocks = List.of(); // пусто = все блоки
        List<String> guns = List.of(
            "tacz:glock_17", "tacz:deagle", "tacz:m1911", "tacz:ak47",
            "tacz:m4a1", "tacz:hk416d", "tacz:scar_h", "tacz:aug",
            "tacz:ump45", "tacz:hk_mp5a5", "tacz:uzi", "tacz:p90",
            "tacz:m870", "tacz:aa12", "tacz:m95", "tacz:ai_awp",
            "tacz:m249", "tacz:rpg7");
    }

    private Config config = new Config();

    @Override
    public void onInitialize() {
        loadConfig();
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClient || player.isCreative() || config.guns.isEmpty()) return;

            String blockId = Registries.BLOCK.getId(state.getBlock()).toString();
            if (!config.blocks.isEmpty() && !config.blocks.contains(blockId)) return;
            if (world.random.nextDouble() >= config.chance) return;

            Item gunItem = Registries.ITEM
                .getOrEmpty(Identifier.of("tacz", "modern_kinetic_gun"))
                .orElse(null);
            if (gunItem == null) return;

            NbtCompound nbt = new NbtCompound();
            nbt.putString("GunId", config.guns.get(world.random.nextInt(config.guns.size())));
            nbt.putString("GunFireMode", "SEMI");

            ItemStack stack = new ItemStack(gunItem);
            stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
            Block.dropStack(world, pos, stack);
        });
    }

    private void loadConfig() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("taczgundrops.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(path)) {
                Config loaded = gson.fromJson(Files.readString(path), Config.class);
                if (loaded != null && loaded.guns != null && loaded.blocks != null) config = loaded;
            } else {
                Files.writeString(path, gson.toJson(config));
            }
        } catch (IOException | com.google.gson.JsonParseException e) {
            LOG.error("Не удалось прочитать конфиг, использую стандартный", e);
        }
    }
}
