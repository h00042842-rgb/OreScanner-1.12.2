package ru.mrbrein.orescanner.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import ru.mrbrein.orescanner.config.ScannerConfig;
import ru.mrbrein.orescanner.data.OreDefinition;
import ru.mrbrein.orescanner.data.OreRegistry;

import java.util.Locale;

public final class OreScannerClient {
    private static final int AUTO_PARTICLE_INTERVAL_TICKS = 60;

    private final OreRegistry oreRegistry;
    private final KeyBinding toggleKey = new KeyBinding(
            "key.orescanner.toggle", Keyboard.KEY_L, "key.categories.orescanner"
    );
    private final KeyBinding nextOreKey = new KeyBinding(
            "key.orescanner.next", Keyboard.KEY_P, "key.categories.orescanner"
    );

    private boolean enabled;
    private boolean previousRightMouseState;
    private int selectedOreIndex;
    private int ticksSinceAutomaticParticle;
    private World activeWorld;
    private BlockPos targetBlock;
    private BlockPos lastScanCenter;

    public OreScannerClient(OreRegistry oreRegistry) {
        this.oreRegistry = oreRegistry;
        int count = oreRegistry.getEntries().size();
        selectedOreIndex = count == 0 ? 0 : Math.min(ScannerConfig.getSelectedOreIndex(), count - 1);
        ScannerConfig.setSelectedOreIndex(selectedOreIndex);
    }

    public void register() {
        ClientRegistry.registerKeyBinding(toggleKey);
        ClientRegistry.registerKeyBinding(nextOreKey);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public int reloadOres() {
        int count = oreRegistry.reload();

        if (count == 0) {
            selectedOreIndex = 0;
            targetBlock = null;
            lastScanCenter = null;
        } else {
            selectedOreIndex = Math.min(selectedOreIndex, count - 1);
            ScannerConfig.setSelectedOreIndex(selectedOreIndex);

            Minecraft minecraft = Minecraft.getMinecraft();
            if (enabled && minecraft.world != null && minecraft.player != null) {
                scanImmediately(minecraft);
            }
        }

        return count;
    }

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.player == null) {
            enabled = false;
            activeWorld = null;
            targetBlock = null;
            lastScanCenter = null;
            previousRightMouseState = false;
            return;
        }

        if (activeWorld != minecraft.world) {
            activeWorld = minecraft.world;
            targetBlock = null;
            lastScanCenter = null;
            ticksSinceAutomaticParticle = 0;
        }

        while (toggleKey.isPressed()) {
            enabled = !enabled;
            ticksSinceAutomaticParticle = 0;

            if (enabled) {
                scanImmediately(minecraft);
            } else {
                targetBlock = null;
                lastScanCenter = null;
            }
        }

        while (nextOreKey.isPressed()) {
            cycleOre(minecraft);
        }

        if (enabled) {
            BlockPos currentPosition = minecraft.player.getPosition();
            OreDefinition selected = oreRegistry.getEntry(selectedOreIndex);

            boolean playerChangedBlock = lastScanCenter == null || !lastScanCenter.equals(currentPosition);
            boolean targetWasRemoved = targetBlock != null && selected != null
                    && minecraft.world.isBlockLoaded(targetBlock, false)
                    && !selected.matches(minecraft.world.getBlockState(targetBlock));

            // Re-scan synchronously on the same tick when the player enters another block
            // or the previously detected ore is removed/replaced. No scan-job queue or wait timer.
            if (playerChangedBlock || targetWasRemoved) {
                scanImmediately(minecraft);
            }
        }

        boolean rightMouseDown = minecraft.currentScreen == null && Mouse.isButtonDown(1);
        if (enabled && rightMouseDown && !previousRightMouseState) {
            emitDirectionalParticles(minecraft);
        }
        previousRightMouseState = rightMouseDown;

        if (!enabled) {
            return;
        }

        ticksSinceAutomaticParticle++;
        if (ticksSinceAutomaticParticle >= AUTO_PARTICLE_INTERVAL_TICKS) {
            emitDirectionalParticles(minecraft);
            ticksSinceAutomaticParticle = 0;
        }
    }

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void onOverlayRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || !enabled) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.world == null) {
            return;
        }

        OreDefinition selected = oreRegistry.getEntry(selectedOreIndex);
        String oreName = selected == null ? "Список руд пуст" : selected.getDisplayName();

        String distanceText;
        if (targetBlock != null) {
            double distance = Math.sqrt(minecraft.player.getDistanceSqToCenter(targetBlock));
            distanceText = String.format(Locale.ROOT, "Расстояние: %.1f блоков", distance);
        } else {
            distanceText = "Расстояние: не обнаружена";
        }

        String header = "СКАНЕР РУД  [ВКЛ.]";
        int textWidth = Math.max(
                minecraft.fontRenderer.getStringWidth(header),
                Math.max(
                        minecraft.fontRenderer.getStringWidth("Руда: " + oreName),
                        minecraft.fontRenderer.getStringWidth(distanceText)
                )
        );
        int x = 7;
        int y = 7;
        int width = textWidth + 12;
        int height = 43;

        Gui.drawRect(x, y, x + width, y + height, 0x99000000);
        minecraft.fontRenderer.drawStringWithShadow(header, x + 6, y + 5, 0xFFFFFFFF);
        minecraft.fontRenderer.drawStringWithShadow("Руда: " + oreName, x + 6, y + 17, 0xFFFFFFFF);
        minecraft.fontRenderer.drawStringWithShadow(distanceText, x + 6, y + 29, 0xFFFFFFFF);
    }

    private void cycleOre(Minecraft minecraft) {
        int count = oreRegistry.getEntries().size();
        if (count == 0) {
            selectedOreIndex = 0;
            targetBlock = null;
            lastScanCenter = null;
            return;
        }

        selectedOreIndex = (selectedOreIndex + 1) % count;
        ScannerConfig.setSelectedOreIndex(selectedOreIndex);
        targetBlock = null;
        lastScanCenter = null;

        if (enabled) {
            scanImmediately(minecraft);
        }
    }

    /**
     * Searches the complete configured sphere in one client tick.
     * The mutable position avoids creating a BlockPos object for every inspected block.
     * Only already-loaded chunks are inspected; this method never loads chunks.
     */
    private void scanImmediately(Minecraft minecraft) {
        OreDefinition selected = oreRegistry.getEntry(selectedOreIndex);
        BlockPos center = minecraft.player.getPosition();
        lastScanCenter = center;
        targetBlock = null;

        if (selected == null) {
            return;
        }

        World world = minecraft.world;
        int radius = ScannerConfig.getSearchRadius();
        int radiusSquared = radius * radius;

        double originX = minecraft.player.posX;
        double originY = minecraft.player.posY + minecraft.player.getEyeHeight();
        double originZ = minecraft.player.posZ;
        double bestDistanceSquared = Double.MAX_VALUE;
        BlockPos bestPosition = null;

        BlockPos.MutableBlockPos mutablePosition = new BlockPos.MutableBlockPos();

        for (int offsetX = -radius; offsetX <= radius; offsetX++) {
            int remainingAfterX = radiusSquared - offsetX * offsetX;
            if (remainingAfterX < 0) {
                continue;
            }

            for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                int remainingAfterZ = remainingAfterX - offsetZ * offsetZ;
                if (remainingAfterZ < 0) {
                    continue;
                }

                int maxY = (int) Math.floor(Math.sqrt(remainingAfterZ));
                for (int offsetY = -maxY; offsetY <= maxY; offsetY++) {
                    mutablePosition.setPos(
                            center.getX() + offsetX,
                            center.getY() + offsetY,
                            center.getZ() + offsetZ
                    );

                    if (!world.isBlockLoaded(mutablePosition, false)) {
                        continue;
                    }

                    if (!selected.matches(world.getBlockState(mutablePosition))) {
                        continue;
                    }

                    double dx = mutablePosition.getX() + 0.5D - originX;
                    double dy = mutablePosition.getY() + 0.5D - originY;
                    double dz = mutablePosition.getZ() + 0.5D - originZ;
                    double distanceSquared = dx * dx + dy * dy + dz * dz;

                    if (distanceSquared < bestDistanceSquared) {
                        bestDistanceSquared = distanceSquared;
                        bestPosition = mutablePosition.toImmutable();
                    }
                }
            }
        }

        targetBlock = bestPosition;
    }

    private void emitDirectionalParticles(Minecraft minecraft) {
        if (targetBlock == null || minecraft.world == null || minecraft.player == null) {
            return;
        }

        Vec3d start = minecraft.player.getPositionEyes(1.0F);
        Vec3d target = new Vec3d(
                targetBlock.getX() + 0.5D,
                targetBlock.getY() + 0.5D,
                targetBlock.getZ() + 0.5D
        );

        Vec3d direction = target.subtract(start);
        double distance = Math.sqrt(direction.x * direction.x + direction.y * direction.y + direction.z * direction.z);
        if (distance < 0.35D) {
            return;
        }

        direction = direction.normalize();
        double maxLength = Math.min(4.6D, distance - 0.15D);

        for (int i = 0; i < 20; i++) {
            double along = 0.55D + i * 0.22D;
            if (along > maxLength) {
                break;
            }

            double x = start.x + direction.x * along;
            double y = start.y + direction.y * along;
            double z = start.z + direction.z * along;
            BlockPos particlePosition = new BlockPos(x, y, z);

            if (minecraft.world.isBlockLoaded(particlePosition, false)
                    && minecraft.world.isAirBlock(particlePosition)) {
                minecraft.world.spawnParticle(
                        EnumParticleTypes.END_ROD,
                        x, y, z,
                        direction.x * 0.015D,
                        direction.y * 0.015D,
                        direction.z * 0.015D
                );
            }
        }
    }
}
