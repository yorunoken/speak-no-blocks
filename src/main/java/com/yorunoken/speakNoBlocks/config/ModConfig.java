package com.yorunoken.speakNoBlocks.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ModConfig {
    public int radius = 16;
    public boolean affectAllPlayers = true;
    public boolean clearInventory = true;

    public List<VoiceEntry> voiceCommands = new ArrayList<>();

    private transient Map<String, List<String>> commandCache = null;
    private int defaultsVersion;

    private static ModConfig INSTANCE;
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("speak-no-blocks.jsonc").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().setLenient().create();
    private static final int VOICE_DEFAULTS_VERSION = 3;

    public static class VoiceEntry {
        public List<String> triggers;
        public List<String> blocks;
    }

    public static ModConfig get() {
        if (INSTANCE == null) {
            load();
        }
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, ModConfig.class);
                if (INSTANCE == null) INSTANCE = new ModConfig();
            } catch (IOException e) {
                e.printStackTrace();
                INSTANCE = new ModConfig();
            }
        } else {
            INSTANCE = new ModConfig();
            INSTANCE.loadDefaultsFromJar();
            INSTANCE.defaultsVersion = VOICE_DEFAULTS_VERSION;
            save();
        }

        if (INSTANCE.defaultsVersion < VOICE_DEFAULTS_VERSION) {
            INSTANCE.mergeDefaultTriggers();
            INSTANCE.defaultsVersion = VOICE_DEFAULTS_VERSION;
            save();
        }

        INSTANCE.buildCache();
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadDefaultsFromJar() {
        String path = "/assets/speak-no-blocks/default_definitions.jsonc";

        try (InputStream in = ModConfig.class.getResourceAsStream(path)) {
            if (in != null) {
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
                List<VoiceEntry> defaults = GSON.fromJson(reader, new TypeToken<List<VoiceEntry>>(){}.getType());

                if (defaults != null) {
                    this.voiceCommands.addAll(defaults);
                    System.out.println("SpeakNoBlocks: Loaded default definitions from JAR.");
                }
            } else {
                System.err.println("SpeakNoBlocks: Could not find default_definitions.jsonc in JAR at " + path);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void mergeDefaultTriggers() {
        ModConfig defaults = new ModConfig();
        defaults.loadDefaultsFromJar();

        if (voiceCommands == null) {
            voiceCommands = new ArrayList<>();
        }

        for (VoiceEntry defaultEntry : defaults.voiceCommands) {
            VoiceEntry existing = voiceCommands.stream()
                    .filter(entry -> entry != null && (
                            Objects.equals(entry.blocks, defaultEntry.blocks)
                                    || entry.triggers != null && entry.triggers.stream()
                                    .anyMatch(trigger -> trigger != null && defaultEntry.triggers.contains(trigger))))
                    .findFirst()
                    .orElse(null);

            if (existing == null) {
                voiceCommands.add(defaultEntry);
                continue;
            }

            if (existing.triggers == null) {
                existing.triggers = new ArrayList<>();
            }

            if (isOreEntry(defaultEntry) && existing.blocks != null) {
                existing.blocks.removeAll(Set.of(
                        "minecraft:coal_block",
                        "minecraft:raw_iron_block",
                        "minecraft:raw_copper_block",
                        "minecraft:raw_gold_block",
                        "minecraft:diamond_block",
                        "minecraft:emerald_block",
                        "minecraft:lapis_block",
                        "minecraft:redstone_block",
                        "minecraft:quartz_block"
                ));
            }

            Set<String> triggers = new HashSet<>();
            for (String trigger : existing.triggers) {
                if (trigger != null) {
                    triggers.add(trigger.toLowerCase(Locale.ROOT));
                }
            }
            for (String trigger : defaultEntry.triggers) {
                if (trigger != null && triggers.add(trigger.toLowerCase(Locale.ROOT))) {
                    existing.triggers.add(trigger);
                }
            }
        }
    }

    private boolean isOreEntry(VoiceEntry entry) {
        return entry.blocks.stream().allMatch(block ->
                block.endsWith("_ore") || block.equals("minecraft:ancient_debris"));
    }

    public Map<String, List<String>> getCommandMap() {
        if (commandCache == null) buildCache();
        return commandCache;
    }

    private void buildCache() {
        commandCache = new HashMap<>();
        if (voiceCommands != null) {
            for (VoiceEntry entry : voiceCommands) {
                for (String trigger : entry.triggers) {
                    commandCache.put(trigger.toLowerCase(Locale.ROOT), entry.blocks);
                }
            }
        }
    }
}