package ru.mrbrein.orescanner.config;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

public final class ScannerConfig {
    private static Configuration configuration;
    private static int searchRadius = 32;
    private static int selectedOreIndex = 0;

    private ScannerConfig() {
    }

    public static void initialize(File directory) {
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("Could not create OreScanner config directory: " + directory);
        }

        configuration = new Configuration(new File(directory, "orescanner.cfg"));
        configuration.load();

        searchRadius = configuration.getInt(
                "searchRadius", "general", 32, 4, 64,
                "Maximum scan distance in blocks. Default: 32."
        );
        selectedOreIndex = configuration.getInt(
                "selectedOreIndex", "client", 0, 0, 100000,
                "Index of the selected ore in ores.txt. Updated automatically."
        );

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    public static int getSearchRadius() {
        return searchRadius;
    }

    public static int getSelectedOreIndex() {
        return selectedOreIndex;
    }

    public static void setSelectedOreIndex(int index) {
        selectedOreIndex = Math.max(0, index);
        if (configuration != null) {
            configuration.get("client", "selectedOreIndex", selectedOreIndex).set(selectedOreIndex);
            configuration.save();
        }
    }
}
