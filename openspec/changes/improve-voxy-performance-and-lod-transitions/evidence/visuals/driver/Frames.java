package visual.mixin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visual.Flight;
@Mixin(GameRenderer.class)
abstract class Frames {
    @Inject(method="render(Lnet/minecraft/client/DeltaTracker;Z)V",at=@At("TAIL"))
    private void frame(DeltaTracker delta, boolean advance, CallbackInfo ci) { Flight.frame(); }
}
