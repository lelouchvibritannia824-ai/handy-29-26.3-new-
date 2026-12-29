
package de.taschenhandy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.taschenhandy.Handy;
import de.taschenhandy.Phone3D;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HandMixin {

    @Shadow
    private void renderPlayerArm(
            PoseStack pose,
            SubmitNodeCollector out,
            int light,
            float equip,
            float swing,
            HumanoidArm arm,
            PlayerRenderState playerState
    ) {}

    @Inject(
            method = "submitHandsWithItems",
            at = @At("HEAD"),
            cancellable = true
    )
    private void taschenhandy$phone(
            float partialTicks,
            PoseStack pose,
            SubmitNodeCollector out,
            PlayerRenderState playerState,
            net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState state,
            CallbackInfo ci
    ) {

        if (playerState.avatarRenderState == null) return;

        if (Handy.mode == Handy.Mode.CAMERA) {
            ci.cancel();

            if (!playerState.avatarRenderState.isInvisible) {
                for (HumanoidArm arm : HumanoidArm.values()) {
                    pose.pushPose();
                    renderPlayerArm(pose, out, 15728880, 0f, 0f, arm, playerState);
                    pose.popPose();
                }
            }

            Phone3D.camera(pose, out, 15728880);
            return;
        }

        if (Handy.mode != Handy.Mode.SMALL) return;

        ci.cancel();

        HumanoidArm arm =
                playerState.avatarRenderState.mainArm.getOpposite();

        if (!playerState.avatarRenderState.isInvisible) {
            pose.pushPose();
            renderPlayerArm(pose, out, 15728880, 0f, 0f, arm, playerState);
            pose.popPose();
        }

        Phone3D.firstPerson(pose, out, 15728880, arm);
    }
}

