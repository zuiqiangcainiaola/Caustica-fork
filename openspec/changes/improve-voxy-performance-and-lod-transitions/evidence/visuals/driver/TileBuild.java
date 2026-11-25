package visual.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visual.Flight;
@Mixin(targets="dev.comfyfluffy.caustica.rt.terrain.VoxyWorldTerrain",remap=false)
abstract class TileBuild {
    @Inject(method="meshTile",at=@At("HEAD"))
    private void tile(int x,int y,int z,@Coerce Object plan,int water,CallbackInfoReturnable<?> ci) {
        Flight.workerPlan.set(plan);
    }
}
