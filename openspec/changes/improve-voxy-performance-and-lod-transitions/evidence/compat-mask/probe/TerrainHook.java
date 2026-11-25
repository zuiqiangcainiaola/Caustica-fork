package test.maskedtiles.mixin;

import dev.comfyfluffy.caustica.rt.accel.RtAccel;
import dev.comfyfluffy.caustica.rt.terrain.RtTerrain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import test.maskedtiles.MaskedTiles;
import java.util.List;

@Mixin(value = RtTerrain.class, remap = false)
abstract class TerrainHook {
    @Inject(method = "staticInstances", at = @At("RETURN"))
    private void maskedTiles$capture(CallbackInfoReturnable<List<RtAccel.Instance>> result) {
        MaskedTiles.poll((RtTerrain) (Object) this, result.getReturnValue());
    }
}
