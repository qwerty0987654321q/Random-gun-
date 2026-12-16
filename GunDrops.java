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

    private static final java.util.Map<String, String> AMMO = java.util.Map.ofEntries(
        java.util.Map.entry("tacz:glock_17", "tacz:9mm"),
        java.util.Map.entry("tacz:deagle", "tacz:50ae"),
        java.util.Map.entry("tacz:m1911", "tacz:45acp"),
        java.util.Map.entry("tacz:ak47", "tacz:762x39"),
        java.util.Map.entry("tacz:m4a1", "tacz:556x45"),
        java.util.Map.entry("tacz:hk416d", "tacz:556x45"),
        java.util.Map.entry("tacz:scar_h", "tacz:308"),
        java.util.Map.entry("tacz:aug", "tacz:556x45"),
        java.util.Map.entry("tacz:ump45", "tacz:45acp"),
        java.util.Map.entry("tacz:hk_mp5a5", "tacz:9mm"),
        java.util.Map.entry("tacz:uzi", "tacz:9mm"),
        java.util.Map.entry("tacz:p90", "tacz:57x28"),
        java.util.Map.entry("tacz:m870", "tacz:12g"),
        java.util.Map.entry("tacz:aa12", "tacz:12g"),
        java.util.Map.entry("tacz:m95", "tacz:50bmg"),
        java.util.Map.entry("tacz:ai_awp", "tacz:338"),
        java.util.Map.entry("tacz:m249", "tacz:556x45"),
        java.util.Map.entry("tacz:rpg7", "tacz:rpg_rocket"));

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
            nbt.putString("GunId", pickGun(pos.getY(), world.random.nextDouble()));
            nbt.putString("GunFireMode", "SEMI");

            ItemStack stack = new ItemStack(gunItem);
            stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
            Block.dropStack(world, pos, stack);

            String ammoId = AMMO.get(nbt.getString("GunId"));
            Item ammoItem = Registries.ITEM
                .getOrEmpty(Identifier.of("tacz", "ammo"))
                .orElse(null);
            if (ammoId != null && ammoItem != null) {
                NbtCompound ammoNbt = new NbtCompound();
                ammoNbt.putString("AmmoId", ammoId);
                int count = ammoId.equals("tacz:rpg_rocket") ? 3 : 30;
                ItemStack ammo = new ItemStack(ammoItem, count);
                ammo.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(ammoNbt));
                Block.dropStack(world, pos, ammo);
            }
        });
    }

    // 0 = пистолеты, 1 = ПП и дробовики, 2 = автоматы, 3 = мощное
    private static int tier(String gunId) {
        return switch (gunId) {
            case "tacz:ump45", "tacz:hk_mp5a5", "tacz:uzi", "tacz:p90", "tacz:m870" -> 1;
            case "tacz:ak47", "tacz:m4a1", "tacz:hk416d", "tacz:scar_h", "tacz:aug", "tacz:aa12" -> 2;
            case "tacz:m95", "tacz:ai_awp", "tacz:m249", "tacz:rpg7" -> 3;
            default -> 0;
        };
    }

    // Шансы групп в зависимости от высоты (чем меньше Y, тем глубже)
    private static double[] tierChances(int y) {
        if (y >= 48) return new double[] {70, 22, 7, 1};
        if (y >= 16) return new double[] {40, 35, 20, 5};
        if (y >= -16) return new double[] {20, 30, 35, 15};
        return new double[] {5, 20, 45, 30};
    }

    private String pickGun(int y, double roll) {
        int[] count = new int[4];
        for (String gun : config.guns) count[tier(gun)]++;

        double[] chances = tierChances(y);
        double total = 0;
        for (int i = 0; i < 4; i++) {
            if (count[i] > 0) total += chances[i];
        }

        double left = roll * total;
        for (String gun : config.guns) {
            int t = tier(gun);
            left -= chances[t] / count[t];
            if (left < 0) return gun;
        }
        return config.guns.get(config.guns.size() - 1);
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
