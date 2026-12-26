package astrotibs.villagenames.mixins.early;

import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StructureVillagePieces.Village.class)
public interface AccessorStructureVillagePiecesVillage {

    @Accessor(value = "startPiece", remap = false)
    StructureVillagePieces.Start getStartPiece();

    @Invoker("getAverageGroundLevel")
    int invokeGetAverageGroundLevel(World world, StructureBoundingBox chunkBox);
}
