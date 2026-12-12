package uz.shahzod.holdmyitems.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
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
        if (item.isEmpty() || item.getItem() == Items.FILLED_MAP || player.isInvisible()) {
            return;
        }

        float time = player.age + tickDelta;
        float deltaTime = Float.isNaN(previousAnimationTime)
            ? 0.0F
            : MathHelper.clamp(time - previousAnimationTime, 0.0F, 1.0F);
        previousAnimationTime = time;
        float smoothFactor = 1.0F - (float) Math.exp(-0.4F * deltaTime);
        float idleTime = time * 0.06F;

        float speed = (float) Math.sqrt(
            player.getVelocity().x * player.getVelocity().x
                + player.getVelocity().z * player.getVelocity().z
        );
        float walkTarget = player.isOnGround() && speed > 0.05F ? 1.0F : 0.0F;
        walkSmooth += (walkTarget - walkSmooth) * smoothFactor;
        float walkTime = time * 0.6F;
        float sneakTarget = player.isSneaking() ? 1.0F : 0.0F;
        sneakSmooth += (sneakTarget - sneakSmooth) * smoothFactor;

        Arm arm = hand == Hand.MAIN_HAND
            ? player.getMainArm()
            : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
        float swingSqrt = MathHelper.sqrt(swingProgress);
        float swingX = -0.3F * MathHelper.sin(swingSqrt * (float) Math.PI);
        float swingY = 0.4F * MathHelper.sin(swingSqrt * (float) (Math.PI * 2.0D));
        float swingZ = -0.4F * MathHelper.sin(swingProgress * (float) Math.PI);

        matrices.push();
        matrices.translate(
            side * (swingX + 0.64000005F),
            swingY - 0.6F + equipProgress * -0.6F,
            swingZ - 0.71999997F
        );
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * 45.0F));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(
            side * MathHelper.sin(swingSqrt * (float) Math.PI) * 70.0F
        ));
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
            side * MathHelper.sin(swingProgress * swingProgress * (float) Math.PI) * -20.0F
        ));

        matrices.translate(side * -1.0F, 3.6F, 3.5F);
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(side * 120.0F));
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(200.0F));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * -135.0F));

        matrices.translate(0.0D, MathHelper.sin(idleTime) * 0.005D, 0.0D);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(
            MathHelper.cos(idleTime) * 0.65F
        ));
        matrices.translate(
            MathHelper.cos(walkTime * 0.5F) * 0.016D * walkSmooth,
            Math.abs(MathHelper.sin(walkTime)) * 0.022D * walkSmooth
                - 0.05D * sneakSmooth,
            0.0D
        );
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(
            MathHelper.sin(walkTime) * 2.0F * walkSmooth
        ));
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(3.5F * sneakSmooth));
        matrices.translate(side * 5.6F, 0.0D, 0.0D);

        PlayerEntityRenderer renderer = (PlayerEntityRenderer) MinecraftClient.getInstance()
            .getEntityRenderDispatcher()
            .getRenderer(player);
        if (arm == Arm.RIGHT) {
            renderer.renderRightArm(matrices, vertexConsumers, light, player);
        } else {
            renderer.renderLeftArm(matrices, vertexConsumers, light, player);
        }
        matrices.pop();
    }
}
