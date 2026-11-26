package visual.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visual.Flight;

@Pseudo
@Mixin(targets="dev.comfyfluffy.caustica.rt.terrain.VoxyFineHandoff",remap=false)
abstract class RecordedBuckets {
    @Inject(method="recorded",at=@At("HEAD"))
    private static void rememberBuckets(@Coerce Object cpu, CallbackInfoReturnable<?> ci) {
        Flight.originalBuckets(cpu);
    }
}
