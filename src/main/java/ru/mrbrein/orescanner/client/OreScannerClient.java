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
    private ScanJob scanJob;
    private long nextScanTime;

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
            scanJob = null;
        } else {
            selectedOreIndex = Math.min(selectedOreIndex, count - 1);
            ScannerConfig.setSelectedOreIndex(selectedOreIndex);
            Minecraft minecraft = Minecraft.getMinecraft();
            if (enabled && minecraft.world != null && minecraft.player != null) {
                startScan(minecraft);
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
            scanJob = null;
            lastScanCenter = null;
            previousRightMouseState = false;
            return;
        }

        if (activeWorld != minecraft.world) {
            activeWorld = minecraft.world;
            targetBlock = null;
            scanJob = null;
            lastScanCenter = null;
            nextScanTime = 0L;
            ticksSinceAutomaticParticle = 0;
        }

        while (toggleKey.isPressed()) {
            enabled = !enabled;
            ticksSinceAutomaticParticle = 0;
            if (enabled) {
                startScan(minecraft);
            } else {
                scanJob = null;
            }
        }

        while (nextOreKey.isPressed()) {
            cycleOre(minecraft);
        }

        boolean rightMouseDown = minecraft.currentScreen == null && Mouse.isButtonDown(1);
        if (enabled && rightMouseDown && !previousRightMouseState) {
            emitDirectionalParticles(minecraft);
        }
        previousRightMouseState = rightMouseDown;

        if (!enabled) {
            return;
        }

        BlockPos currentPosition = minecraft.player.getPosition();
        if (scanJob != null && hasMoved(scanJob.center, currentPosition, 16.0D)) {
            startScan(minecraft);
        } else if (scanJob == null &&
                (lastScanCenter == null || hasMoved(lastScanCenter, currentPosition, 16.0D)
                        || minecraft.world.getTotalWorldTime() >= nextScanTime)) {
            startScan(minecraft);
        }

        processScan(minecraft);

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
        } else if (scanJob != null) {
            distanceText = "Расстояние: поиск...";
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
            scanJob = null;
            return;
        }

        selectedOreIndex = (selectedOreIndex + 1) % count;
        ScannerConfig.setSelectedOreIndex(selectedOreIndex);
        targetBlock = null;
        scanJob = null;
        nextScanTime = 0L;

        if (enabled) {
            startScan(minecraft);
        }
    }

    private void startScan(Minecraft minecraft) {
        OreDefinition selected = oreRegistry.getEntry(selectedOreIndex);
        targetBlock = null;
        lastScanCenter = minecraft.player.getPosition();

        if (selected == null) {
            scanJob = null;
            return;
        }

        scanJob = new ScanJob(
                minecraft.player,
                ScannerConfig.getSearchRadius(),
                selected
        );
    }

    private void processScan(Minecraft minecraft) {
        if (scanJob == null) {
            return;
        }

        int budget = ScannerConfig.getScanBudgetPerTick();
        for (int checked = 0; checked < budget; checked++) {
            BlockPos position = scanJob.nextPosition();
            if (position == null) {
                targetBlock = scanJob.bestBlock;
                scanJob = null;
                nextScanTime = minecraft.world.getTotalWorldTime() + 12L;
                return;
            }

            if (!minecraft.world.isBlockLoaded(position, false)) {
                continue;
            }

            if (scanJob.definition.matches(minecraft.world.getBlockState(position))) {
                double dx = position.getX() + 0.5D - scanJob.originX;
                double dy = position.getY() + 0.5D - scanJob.originY;
                double dz = position.getZ() + 0.5D - scanJob.originZ;
                double distanceSq = dx * dx + dy * dy + dz * dz;

                if (distanceSq < scanJob.bestDistanceSq) {
                    scanJob.bestDistanceSq = distanceSq;
                    scanJob.bestBlock = position.toImmutable();
                }
            }
        }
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

    private static boolean hasMoved(BlockPos first, BlockPos second, double maxDistanceSq) {
        double dx = first.getX() - second.getX();
        double dy = first.getY() - second.getY();
        double dz = first.getZ() - second.getZ();
        return dx * dx + dy * dy + dz * dz > maxDistanceSq;
    }

    private static final class ScanJob {
        private final BlockPos center;
        private final int radiusSq;
        private final OreDefinition definition;
        private final double originX;
        private final double originY;
        private final double originZ;

        private int x;
        private int z;
        private int y;
        private int maxY;
        private boolean columnInitialized;

        private BlockPos bestBlock;
        private double bestDistanceSq = Double.MAX_VALUE;

        private ScanJob(net.minecraft.entity.player.EntityPlayer player, int radius, OreDefinition definition) {
            this.center = player.getPosition();
            this.radiusSq = radius * radius;
            this.definition = definition;
            this.originX = player.posX;
            this.originY = player.posY + player.getEyeHeight();
            this.originZ = player.posZ;
            this.x = -radius;
            this.z = -radius;
        }

        private BlockPos nextPosition() {
            int radius = (int) Math.sqrt(radiusSq);
            while (x <= radius) {
                if (z > radius) {
                    x++;
                    z = -radius;
                    columnInitialized = false;
                    continue;
                }

                int horizontalDistanceSq = x * x + z * z;
                if (horizontalDistanceSq > radiusSq) {
                    z++;
                    columnInitialized = false;
                    continue;
                }

                if (!columnInitialized) {
                    maxY = (int) Math.floor(Math.sqrt(radiusSq - horizontalDistanceSq));
                    y = -maxY;
                    columnInitialized = true;
                }

                if (y <= maxY) {
                    int currentY = y++;
                    return center.add(x, currentY, z);
                }

                z++;
                columnInitialized = false;
            }

            return null;
        }
    }
}
