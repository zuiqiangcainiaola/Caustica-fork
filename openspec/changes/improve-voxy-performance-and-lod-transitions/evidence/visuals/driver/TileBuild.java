package visual.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visual.Flight;
@Mixin(targets="dev.comfyfluffy.caustica.rt.terrain.VoxyWorldTerrain",remap=false)
abstract class TileBuild {
    private static final String TILE = "meshTile(IIILdev/comfyfluffy/caustica/rt/terrain/VoxyLodTile;";
    private static final String RESULT = ")Ldev/comfyfluffy/caustica/rt/terrain/RtTerrainMesher$CpuSection;";

    @Group(name="visualTilePlan",min=1,max=1)
    @Inject(method=TILE+"I"+RESULT,at=@At("HEAD"),require=0)
    private void baseline(int x,int y,int z,@Coerce Object plan,int water,CallbackInfoReturnable<?> ci) {
        Flight.workerPlan.set(plan);
    }

    @Group(name="visualTilePlan",min=1,max=1)
    @Inject(method=TILE+"Ldev/comfyfluffy/caustica/rt/terrain/VoxyFaceMaterials;"+RESULT,at=@At("HEAD"),require=0)
    private void materialFaces(int x,int y,int z,@Coerce Object plan,@Coerce Object materials,CallbackInfoReturnable<?> ci) {
        Flight.workerPlan.set(plan);
    }
}
