package uz.shahzod.holdmyitems.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    private static float sneakSmooth = 0.0F;
    private static float walkSmooth = 0.0F;
    private static float previousAnimationTime = Float.NaN;

    @Inject(
        method = "renderFirstPersonItem",
        at = @At("HEAD")
    )
    private void holdMyItems$animateHand(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        if (hand != Hand.MAIN_HAND) {
            return;
        }

        float time = player.age + tickDelta;
        float deltaTime = Float.isNaN(previousAnimationTime)
            ? 0.0F
            : MathHelper.clamp(time - previousAnimationTime, 0.0F, 1.0F);
        previousAnimationTime = time;
        float smoothFactor = 1.0F - (float) Math.exp(-0.4F * deltaTime);
        float idleTime = time * 0.06F;

        matrices.translate(0.0D, MathHelper.sin(idleTime) * 0.005D, 0.0D);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(
            MathHelper.cos(idleTime) * 0.65F
        ));

        float speed = (float) Math.sqrt(
            player.getVelocity().x * player.getVelocity().x
                + player.getVelocity().z * player.getVelocity().z
        );
        float walkTarget = player.isOnGround() && speed > 0.05F ? 1.0F : 0.0F;
        walkSmooth += (walkTarget - walkSmooth) * smoothFactor;

        float walkTime = time * 0.6F;
        matrices.translate(
            MathHelper.cos(walkTime * 0.5F) * 0.016D * walkSmooth,
            Math.abs(MathHelper.sin(walkTime)) * 0.022D * walkSmooth,
            0.0D
        );
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
            MathHelper.sin(walkTime) * 2.0F * walkSmooth
        ));

        float sneakTarget = player.isSneaking() ? 1.0F : 0.0F;
        sneakSmooth += (sneakTarget - sneakSmooth) * smoothFactor;
        matrices.translate(0.0D, -0.05D * sneakSmooth, 0.0D);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(3.5F * sneakSmooth));

        if (swingProgress > 0.0F) {
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
                -12.0F * MathHelper.sin(swingProgress * (float) Math.PI)
            ));
        }
    }
}
