package ru.mrbrein.orescanner.data;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;

public final class OreDefinition {
    private final String registryName;
    private final String displayName;
    private final Block block;
    private final int metadata;

    public OreDefinition(String registryName, String displayName, Block block, int metadata) {
        this.registryName = registryName;
        this.displayName = displayName;
        this.block = block;
        this.metadata = metadata;
    }

    public String getRegistryName() {
        return registryName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Block getBlock() {
        return block;
    }

    public int getMetadata() {
        return metadata;
    }

    public boolean matches(IBlockState state) {
        if (state == null || state.getBlock() != block) {
            return false;
        }
        return metadata < 0 || block.getMetaFromState(state) == metadata;
    }
}
