package de.taschenhandy.mixin;

import de.taschenhandy.Handy;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class FovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void taschenhandy$zoom(Camera camera, float partial, boolean useSetting, CallbackInfoReturnable<Float> cir) {
        // nur die Welt zoomen, nicht die Haende
        if (useSetting && Handy.mode == Handy.Mode.CAMERA) cir.setReturnValue(cir.getReturnValueF() / Handy.zoom);
    }

    // F5 mit Kamera: Arme und Gehaeuse genau wie in der Ich-Ansicht
    @Redirect(method = "renderItemInHand", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean taschenhandy$hands(CameraType type) {
        if (Handy.mode != Handy.Mode.CAMERA) return type.isFirstPerson();
        if (!type.isFirstPerson()) Handy.handsInF5 = true;
        return true;
    }
}
