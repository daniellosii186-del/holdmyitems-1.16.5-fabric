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
        time *= 0.08F;

        matrices.translate(0.0D, MathHelper.sin(time) * 0.006D, 0.0D);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(MathHelper.cos(time) * 0.8F));

        net.minecraft.entity.player.PlayerEntity playerEntity = player;
        float speed = (float) Math.sqrt(
            playerEntity.getVelocity().x * playerEntity.getVelocity().x
                + playerEntity.getVelocity().z * playerEntity.getVelocity().z
        );
        float walkTarget = playerEntity.isOnGround() && speed > 0.05F ? 1.0F : 0.0F;
        walkSmooth += (walkTarget - walkSmooth) * 0.1F;

        float walkTime = (playerEntity.age + tickDelta) * 0.6F;
        matrices.translate(
            MathHelper.cos(walkTime * 0.5F) * 0.012D * walkSmooth,
            Math.abs(MathHelper.sin(walkTime)) * 0.015D * walkSmooth,
            0.0D
        );
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
            MathHelper.sin(walkTime) * 1.5F * walkSmooth
        ));

        float sneakTarget = playerEntity.isSneaking() ? 1.0F : 0.0F;
        sneakSmooth += (sneakTarget - sneakSmooth) * 0.12F;
        matrices.translate(0.0D, -0.08D * sneakSmooth, 0.0D);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(5.0F * sneakSmooth));

        if (swingProgress > 0.0F) {
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
                -12.0F * MathHelper.sin(swingProgress * (float) Math.PI)
            ));
        }
    }
}
