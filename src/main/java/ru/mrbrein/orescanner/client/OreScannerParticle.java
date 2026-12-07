package ru.mrbrein.orescanner.client;

import net.minecraft.client.particle.ParticleEndRod;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Ore scanner's softer, larger variation of the vanilla End Rod particle.
 * The original particle motion, animation and lifetime are retained.
 */
@SideOnly(Side.CLIENT)
public final class OreScannerParticle extends ParticleEndRod {
    public OreScannerParticle(
            World world,
            double x, double y, double z,
            double motionX, double motionY, double motionZ
    ) {
        super(world, x, y, z, motionX, motionY, motionZ);

        this.particleScale *= 2.0F;
        this.setRBGColorF(0.80F, 0.80F, 0.80F);
        this.setAlphaF(0.60F);
    }
}
