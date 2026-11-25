package visual.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visual.Flight;
@Mixin(targets="dev.comfyfluffy.caustica.rt.terrain.RtTerrain",remap=false)
abstract class Upload {
    @Inject(method="submitTerrainBuild",at=@At("HEAD"))
    private void upload(@Coerce Object ctx,@Coerce Object task,@Coerce Object prepared,CallbackInfo ci) {
        Flight.upload(task,prepared);
    }
}
