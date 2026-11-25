package test.compatframes;

import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.comfyfluffy.caustica.rt.RtComposite;

@Mixin(GameRenderer.class)
abstract class DimensionFrames {
    @Unique private ResourceKey<Level> compatFrames$last;
    @Unique private int compatFrames$crossing;
    @Unique private int compatFrames$index;
    @Unique private long compatFrames$until;

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("TAIL"))
    private void compatFrames$save(DeltaTracker delta, boolean advance, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ResourceKey<Level> current = mc.level.dimension();
        long now = System.nanoTime();
        if (compatFrames$last != current) {
            if (compatFrames$last != null) {
                compatFrames$crossing++;
                compatFrames$index = 0;
                compatFrames$until = now + 3_000_000_000L;
            }
            compatFrames$last = current;
        }
        if (compatFrames$crossing == 0 || now > compatFrames$until) return;
        String file = String.format(Locale.ROOT, "dim-frame-%02d-%04d.png",
                compatFrames$crossing, compatFrames$index++);
        Screenshot.grab(mc.gameDirectory, file, mc.gameRenderer.mainRenderTarget(), 1,
                result -> System.out.println("C_FRAME_SAVED " + file + " " + result.getString()));
        System.out.printf(Locale.ROOT, "C_FRAME %s dimension=%s ns=%d rt_serial=%d%n",
                file, current.identifier(), now, RtComposite.frameCounter());
    }
}
