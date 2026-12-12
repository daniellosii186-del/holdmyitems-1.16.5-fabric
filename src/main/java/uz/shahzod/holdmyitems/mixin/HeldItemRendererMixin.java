package uz.shahzod.holdmyitems.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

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

    @Redirect(
        method = "renderFirstPersonItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformation$Mode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
        )
    )
    private void holdmyitems$renderItemInGrip(
        HeldItemRenderer heldItemRenderer,
        LivingEntity entity,
        ItemStack item,
        ModelTransformation.Mode mode,
        boolean leftHanded,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light
    ) {
        boolean canRenderArm = item.getItem() != Items.FILLED_MAP
            && (!(entity instanceof AbstractClientPlayerEntity)
                || !((AbstractClientPlayerEntity) entity).isInvisible());

        matrices.push();
        if (canRenderArm) {
            Arm arm = leftHanded ? Arm.LEFT : Arm.RIGHT;
            renderArmHoldingItem(matrices, vertexConsumers, light, 0.0F, 0.0F, arm);
        }
        heldItemRenderer.renderItem(
            entity,
            item,
            mode,
            leftHanded,
            matrices,
            vertexConsumers,
            light
        );
        matrices.pop();
    }
}
