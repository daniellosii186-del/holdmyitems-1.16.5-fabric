package uz.shahzod.holdmyitems.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Unique
    private static float holdmyitems$walkAmount;
    @Unique
    private static float holdmyitems$sneakAmount;
    @Unique
    private static float holdmyitems$previousTime = Float.NaN;

    @Shadow
    protected abstract void renderArmHoldingItem(
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        float equipProgress,
        float swingProgress,
        Arm arm
    );

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void holdmyitems$beginPose(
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
        matrices.push();

        float time = player.age + tickDelta;
        if (hand == Hand.MAIN_HAND) {
            float deltaTime = Float.isNaN(holdmyitems$previousTime)
                ? 0.0F
                : MathHelper.clamp(time - holdmyitems$previousTime, 0.0F, 1.0F);
            holdmyitems$previousTime = time;
            float blend = 1.0F - (float) Math.exp(-12.0F * deltaTime);
            float horizontalSpeed = (float) Math.sqrt(
                player.getVelocity().x * player.getVelocity().x
                    + player.getVelocity().z * player.getVelocity().z
            );
            float walkTarget = player.isOnGround() && horizontalSpeed > 0.05F ? 1.0F : 0.0F;
            float sneakTarget = player.isSneaking() ? 1.0F : 0.0F;
            holdmyitems$walkAmount += (walkTarget - holdmyitems$walkAmount) * blend;
            holdmyitems$sneakAmount += (sneakTarget - holdmyitems$sneakAmount) * blend;
        }

        float idle = time * 0.055F;
        float walk = time * 0.62F;
        matrices.translate(
            MathHelper.cos(walk * 0.5F) * 0.012D * holdmyitems$walkAmount,
            MathHelper.sin(idle) * 0.004D
                + Math.abs(MathHelper.sin(walk)) * 0.018D * holdmyitems$walkAmount
                - 0.025D * holdmyitems$sneakAmount,
            0.0D
        );
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(
            MathHelper.cos(idle) * 0.45F + 2.0F * holdmyitems$sneakAmount
        ));
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
            MathHelper.sin(walk) * 1.4F * holdmyitems$walkAmount
        ));

        if (!item.isEmpty() && item.getItem() != Items.FILLED_MAP && !player.isInvisible()) {
            Arm arm = hand == Hand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
            renderArmHoldingItem(matrices, vertexConsumers, light, equipProgress, swingProgress, arm);
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void holdmyitems$endPose(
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
        matrices.pop();
    }
}
