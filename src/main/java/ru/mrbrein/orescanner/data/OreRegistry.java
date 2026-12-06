package ru.mrbrein.orescanner.data;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import ru.mrbrein.orescanner.OreScannerMod;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class OreRegistry {
    private final File configFile;
    private final List<OreDefinition> entries = new ArrayList<OreDefinition>();

    public OreRegistry(File scannerDirectory) {
        this.configFile = new File(scannerDirectory, "ores.txt");
    }

    public int reload() {
        entries.clear();
        ensureDefaultFile();

        if (!configFile.isFile()) {
            OreScannerMod.LOGGER.error("Ore list does not exist: {}", configFile.getAbsolutePath());
            return 0;
        }

        try (BufferedReader reader = Files.newBufferedReader(configFile.toPath(), StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();

                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                String[] parts = trimmed.split("\\|", 3);
                if (parts.length != 3) {
                    OreScannerMod.LOGGER.warn("Ignoring invalid ores.txt line {}: expected 3 fields", lineNumber);
                    continue;
                }

                String blockId = parts[0].trim();
                String metadataText = parts[1].trim();
                String displayName = parts[2].trim();

                if (blockId.isEmpty() || displayName.isEmpty()) {
                    OreScannerMod.LOGGER.warn("Ignoring invalid ores.txt line {}: empty block ID or display name", lineNumber);
                    continue;
                }

                int metadata;
                if ("*".equals(metadataText)) {
                    metadata = -1;
                } else {
                    try {
                        metadata = Integer.parseInt(metadataText);
                    } catch (NumberFormatException exception) {
                        OreScannerMod.LOGGER.warn("Ignoring ores.txt line {}: invalid metadata '{}'", lineNumber, metadataText);
                        continue;
                    }
                    if (metadata < 0 || metadata > 15) {
                        OreScannerMod.LOGGER.warn("Ignoring ores.txt line {}: metadata must be between 0 and 15, or *", lineNumber);
                        continue;
                    }
                }

                ResourceLocation location;
                try {
                    location = new ResourceLocation(blockId);
                } catch (RuntimeException exception) {
                    OreScannerMod.LOGGER.warn("Ignoring ores.txt line {}: invalid registry name '{}'", lineNumber, blockId);
                    continue;
                }

                if (!Block.REGISTRY.containsKey(location)) {
                    OreScannerMod.LOGGER.warn("Unknown block '{}' on ores.txt line {}; entry skipped", blockId, lineNumber);
                    continue;
                }

                Block block = Block.REGISTRY.getObject(location);
                if (block == null || block == Blocks.AIR) {
                    OreScannerMod.LOGGER.warn("Block '{}' on ores.txt line {} is not a valid ore target", blockId, lineNumber);
                    continue;
                }

                entries.add(new OreDefinition(location.toString(), displayName, block, metadata));
            }
        } catch (IOException exception) {
            OreScannerMod.LOGGER.error("Could not read ores.txt", exception);
        }

        OreScannerMod.LOGGER.info("Loaded {} ore entries from {}", entries.size(), configFile.getAbsolutePath());
        return entries.size();
    }

    public List<OreDefinition> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public OreDefinition getEntry(int index) {
        if (index < 0 || index >= entries.size()) {
            return null;
        }
        return entries.get(index);
    }

    public File getConfigFile() {
        return configFile;
    }

    private void ensureDefaultFile() {
        if (configFile.isFile()) {
            return;
        }

        File parent = configFile.getParentFile();
        if (!parent.exists() && !parent.mkdirs()) {
            OreScannerMod.LOGGER.error("Could not create ore config directory: {}", parent.getAbsolutePath());
            return;
        }

        try (InputStream input = OreRegistry.class.getResourceAsStream("/assets/orescanner/ores.txt")) {
            if (input == null) {
                OreScannerMod.LOGGER.error("Bundled ores.txt resource is missing");
                return;
            }
            Files.copy(input, configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            OreScannerMod.LOGGER.error("Could not create default ores.txt", exception);
        }
    }
}
