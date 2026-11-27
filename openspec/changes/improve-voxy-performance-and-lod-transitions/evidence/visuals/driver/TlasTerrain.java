package visual.mixin;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visual.Flight;

@Mixin(targets="dev.comfyfluffy.caustica.rt.accel.RtAccel", remap=false)
abstract class TlasTerrain {
    @Inject(method="prepareTlas", at=@At("HEAD"))
    private static void terrainInstances(@Coerce Object ctx, List<?> base, List<?> dynamic, @Coerce Object ring,
                                         @Coerce Object use, CallbackInfoReturnable<?> callback) {
        Flight.rememberTerrainTlas(base);
    }
}
