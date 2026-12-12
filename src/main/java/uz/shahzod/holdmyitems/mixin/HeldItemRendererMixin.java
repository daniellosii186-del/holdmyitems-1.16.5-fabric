package uz.shahzod.holdmyitems.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Shadow
    private void renderArmHoldingItem(
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        float equipProgress,
        float swingProgress,
        Arm arm
    ) {
        throw new AssertionError();
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformation$Mode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            shift = At.Shift.AFTER
        )
    )
    private void holdmyitems$renderArmWithActionPose(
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
        if (!holdmyitems$isEating(player, hand, item) || player.isInvisible()) {
            return;
        }

        Arm arm = hand == Hand.MAIN_HAND
            ? player.getMainArm()
            : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;

        matrices.push();
        matrices.translate(-side * 0.56D, 0.52D + equipProgress * 0.6D, 0.72D);
        renderArmHoldingItem(matrices, vertexConsumers, light, equipProgress, swingProgress, arm);
        matrices.pop();
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void holdmyitems$renderArmForHeldItem(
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
        if (
            item.isEmpty()
                || item.getItem() == Items.FILLED_MAP
                || player.isInvisible()
                || holdmyitems$isEating(player, hand, item)
        ) {
            return;
        }

        Arm arm = hand == Hand.MAIN_HAND
            ? player.getMainArm()
            : player.getMainArm().getOpposite();
        matrices.push();
        renderArmHoldingItem(matrices, vertexConsumers, light, equipProgress, swingProgress, arm);
        matrices.pop();
    }

    @Unique
    private static boolean holdmyitems$isEating(
        AbstractClientPlayerEntity player,
        Hand hand,
        ItemStack item
    ) {
        if (!player.isUsingItem() || player.getActiveHand() != hand) {
            return false;
        }

        UseAction action = item.getUseAction();
        return action == UseAction.EAT || action == UseAction.DRINK;
    }
}
