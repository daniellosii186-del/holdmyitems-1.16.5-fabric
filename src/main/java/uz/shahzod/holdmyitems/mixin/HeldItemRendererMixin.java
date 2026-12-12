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
import net.minecraft.item.CrossbowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3f;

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
        if (item.isEmpty() || item.getItem() == Items.FILLED_MAP || player.isInvisible()) {
            return;
        }

        Arm arm = hand == Hand.MAIN_HAND
            ? player.getMainArm()
            : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;

        matrices.push();
        if (holdmyitems$isActiveUse(player, hand, item) && player.getItemUseTimeLeft() > 0) {
            holdmyitems$applyUseActionPose(
                matrices,
                player,
                tickDelta,
                arm,
                item,
                equipProgress
            );
        } else if (item.getItem() == Items.CROSSBOW) {
            holdmyitems$applyCrossbowIdlePose(
                matrices,
                arm,
                item,
                swingProgress,
                equipProgress
            );
        } else {
            float swingSqrt = MathHelper.sqrt(swingProgress);
            float swingX = -0.4F * MathHelper.sin(swingSqrt * (float) Math.PI);
            float swingY = 0.2F * MathHelper.sin(swingSqrt * ((float) Math.PI * 2.0F));
            float swingZ = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);
            matrices.translate(side * swingX, swingY, swingZ);
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
            holdmyitems$applySwingOffset(matrices, arm, swingProgress);
        }

        renderArmHoldingItem(matrices, vertexConsumers, light, 0.0F, 0.0F, arm);
        matrices.pop();
    }

    @Unique
    private static boolean holdmyitems$isActiveUse(
        AbstractClientPlayerEntity player,
        Hand hand,
        ItemStack item
    ) {
        if (!player.isUsingItem() || player.getActiveHand() != hand) {
            return false;
        }

        return item.getUseAction() != UseAction.NONE;
    }

    @Unique
    private static void holdmyitems$applyEquipOffset(
        MatrixStack matrices,
        Arm arm,
        float equipProgress
    ) {
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
        matrices.translate(side * 0.56F, -0.52F + equipProgress * -0.6F, -0.72F);
    }

    @Unique
    private static void holdmyitems$applySwingOffset(
        MatrixStack matrices,
        Arm arm,
        float swingProgress
    ) {
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
        float swingSin = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * (45.0F + swingSin * -20.0F)));
        float swingSqrt = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(side * swingSqrt * -20.0F));
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(swingSqrt * -80.0F));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * -45.0F));
    }

    @Unique
    private static void holdmyitems$applyUseActionPose(
        MatrixStack matrices,
        AbstractClientPlayerEntity player,
        float tickDelta,
        Arm arm,
        ItemStack item,
        float equipProgress
    ) {
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
        UseAction action = item.getUseAction();

        if (item.getItem() == Items.CROSSBOW) {
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
            matrices.translate(side * -0.4785682F, -0.094387F, 0.05731531F);
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-11.935F));
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * 65.3F));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(side * -9.785F));
        } else if (action == UseAction.EAT || action == UseAction.DRINK) {
            float remaining = player.getItemUseTimeLeft() - tickDelta + 1.0F;
            float progress = remaining / item.getMaxUseTime();
            if (progress < 0.8F) {
                float bob = MathHelper.abs(MathHelper.cos(remaining / 4.0F * (float) Math.PI) * 0.1F);
                matrices.translate(0.0F, bob, 0.0F);
            }
            float eased = 1.0F - (float) Math.pow(progress, 27.0D);
            matrices.translate(eased * 0.6F * side, eased * -0.5F, 0.0F);
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * eased * 90.0F));
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(eased * 10.0F));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(side * eased * 30.0F));
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
        } else if (action == UseAction.BLOCK) {
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
        } else if (action == UseAction.BOW) {
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
            matrices.translate(side * -0.2785682F, 0.18344387F, 0.15731531F);
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-13.935F));
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * 35.3F));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(side * -9.785F));
        } else if (action == UseAction.SPEAR) {
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
            matrices.translate(side * -0.5F, 0.7F, 0.1F);
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-55.0F));
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * 35.3F));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(side * -9.785F));
        } else {
            holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
        }
    }

    @Unique
    private static void holdmyitems$applyCrossbowIdlePose(
        MatrixStack matrices,
        Arm arm,
        ItemStack item,
        float swingProgress,
        float equipProgress
    ) {
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
        float swingSqrt = MathHelper.sqrt(swingProgress);
        float swingX = -0.4F * MathHelper.sin(swingSqrt * (float) Math.PI);
        float swingY = 0.2F * MathHelper.sin(swingSqrt * ((float) Math.PI * 2.0F));
        float swingZ = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);
        matrices.translate(side * swingX, swingY, swingZ);
        holdmyitems$applyEquipOffset(matrices, arm, equipProgress);
        holdmyitems$applySwingOffset(matrices, arm, swingProgress);

        if (CrossbowItem.isCharged(item) && swingProgress < 0.001F) {
            matrices.translate(side * -0.641864F, 0.0F, 0.0F);
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * 10.0F));
        }
    }
}
