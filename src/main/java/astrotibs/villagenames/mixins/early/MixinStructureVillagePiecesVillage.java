package astrotibs.villagenames.mixins.early;

import astrotibs.villagenames.config.village.VillageGeneratorConfigHandler;
import astrotibs.villagenames.village.StructureVillageVN;
import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives every village building one ground level that is measured once, for the whole building, and saved.
 * Buildings from other mods ask getAverageGroundLevel for it. Vanilla would only measure the chunk being built.
 * Lower priority runs first here, ahead of RWG2's mixin, which rejects water per chunk and leaves half a building.
 */
@Mixin(value = StructureVillagePieces.Village.class, priority = 500)
public abstract class MixinStructureVillagePiecesVillage extends StructureComponent {

    @Unique
    private static final int villagenames$NOT_MEASURED = -2;

    /** Planned before this was saved. It may be half built, so it is finished the way it was started. */
    @Unique
    private static final int villagenames$OLD_VILLAGE = -3;

    /** Height of the first air block on the road outside the door, or -1 if nothing should be built here. */
    @Unique
    private int villagenames$groundLevel = villagenames$NOT_MEASURED;

    @Inject(method = "getAverageGroundLevel", at = @At("HEAD"), cancellable = true)
    private void villagenames$measureOnce(World world, StructureBoundingBox chunkBox, CallbackInfoReturnable<Integer> cir) {
        if (!VillageGeneratorConfigHandler.newVillageGenerator || this.coordBaseMode < 0
            || this.villagenames$groundLevel == villagenames$OLD_VILLAGE) return;
        if (this.villagenames$groundLevel == villagenames$NOT_MEASURED) {
            int measured = this.villagenames$measure(world);
            // Measuring can load a chunk that builds part of this village and measures this building first
            if (this.villagenames$groundLevel == villagenames$NOT_MEASURED) this.villagenames$groundLevel = measured;
        }
        cir.setReturnValue(this.villagenames$groundLevel);
    }

    /** The road outside the door decides, so that the door opens onto it on any slope. Our own pieces find their own height. */
    @Unique
    private int villagenames$measure(World world) {
        int level = -1;
        boolean isModBuilding = StructureVillageVN.isModBuilding(this);
        if (isModBuilding) {
            int width = this.coordBaseMode % 2 == 0 ? this.boundingBox.getXSize() : this.boundingBox.getZSize();
            int door = StructureVillageVN.getDoorPosition(this, width);
            level = StructureVillageVN.getAboveTopmostSolidOrLiquidBlockVN(world, this.getXWithOffset(door, -1), this.getZWithOffset(door, -1));
        }
        // The box is still at the height it was planned at, so look at the ground at any height
        if (level < 0) level = StructureVillageVN.getMedianGroundLevel(world, StructureVillageVN.expandBB(this.boundingBox, 0), true, (byte) 1, this.coordBaseMode);
        if (level < 0) return villagenames$NOT_MEASURED; // Nothing there yet, so the next chunk tries again
        return StructureVillageVN.isBadSite(world, StructureVillageVN.getBuildArea(this), level, !isModBuilding) ? -1 : level;
    }

    /** Thaumcraft's tower fills its foundation far beyond its own box, which leaves a slab on slopes. */
    @Inject(method = "func_151554_b", at = @At("HEAD"), cancellable = true)
    private void villagenames$keepFoundationUnderBuilding(World world, Block block, int meta, int u, int v, int w, StructureBoundingBox chunkBox, CallbackInfo ci) {
        if (this.villagenames$groundLevel >= 0 && StructureVillageVN.isModBuilding(this)
            && !StructureVillageVN.expandBB(this.boundingBox, 1).isVecInside(this.getXWithOffset(u, w), 64, this.getZWithOffset(u, w))) ci.cancel();
    }

    @Inject(method = "func_143012_a", at = @At("TAIL"))
    private void villagenames$save(NBTTagCompound tag, CallbackInfo ci) {
        tag.setInteger("VNSiteLevel", this.villagenames$groundLevel);
    }

    @Inject(method = "func_143011_b", at = @At("TAIL"))
    private void villagenames$load(NBTTagCompound tag, CallbackInfo ci) {
        this.villagenames$groundLevel = tag.hasKey("VNSiteLevel") ? tag.getInteger("VNSiteLevel") : villagenames$OLD_VILLAGE;
    }
}
