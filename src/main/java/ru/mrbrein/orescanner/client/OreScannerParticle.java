package ru.mrbrein.orescanner.client;

import net.minecraft.client.particle.ParticleEndRod;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A smaller, dimmer variation of the vanilla End Rod particle.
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

        this.particleScale *= 0.65F;
        this.setRBGColorF(0.62F, 0.62F, 0.62F);
        this.setAlphaF(0.38F);
    }
}
