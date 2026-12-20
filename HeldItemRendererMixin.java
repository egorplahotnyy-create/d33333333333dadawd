package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SwingAnim: предмет в руке меньше, а при ударе уходит вперёд и вращается (3D).
 * Оба метода стабильны между версиями; require = 0, чтобы при смене имён игра не падала.
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "applyEquipOffset", at = @At("TAIL"), require = 0)
    private void visualclient$smaller(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
        if (!Module.SWING_ANIM.enabled) return;
        float k = Config.swingScale / 100f;
        matrices.scale(k, k, k);
    }

    /** ViewModel: сдвиг рук по осям. Z положительный - вперёд от камеры. */
    @Inject(method = "applyEquipOffset", at = @At("TAIL"), require = 0)
    private void visualclient$viewModel(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
        if (!Module.VIEW_MODEL.enabled) return;
        matrices.translate(Config.vmX, Config.vmY, -Config.vmZ);
    }

    /**
     * Hands3D: руки читаются объёмными. Лёгкий поворот по трём осям даёт перспективу,
     * а наклон от скорости и прыжка и покачивание при ходьбе - ощущение веса.
     */
    @Inject(method = "applyEquipOffset", at = @At("TAIL"), require = 0)
    private void visualclient$hands3d(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
        if (!Module.HANDS_3D.enabled) return;
        float power = switch (Config.hands3dMode) { case 0 -> 0.6f; case 2 -> 1.5f; default -> 1.0f; };
        float side = arm == Arm.RIGHT ? 1f : -1f;
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-9f * power));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 12f * power));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -7f * power));
        matrices.translate(side * 0.02f * power, -0.015f * power, -0.03f * power);

        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        float speed = (float) Math.min(0.3, p.getVelocity().horizontalLength());
        float t = (System.nanoTime() / 1_000_000L % 100000L) / 1000f;
        float bob = MathHelper.sin(t * 9f) * speed;
        float lift = (float) MathHelper.clamp(-p.getVelocity().y, -0.6, 0.6);
        matrices.translate(side * 0.05f * bob * power, -0.04f * Math.abs(bob) * power - 0.05f * lift * power, 0f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((8f * lift + 10f * speed) * power));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 25f * bob * power));
    }

    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        if (!Module.SWING_ANIM.enabled) return;
        ci.cancel();
        if (swingProgress <= 0f) return;

        float side = arm == Arm.RIGHT ? 1f : -1f;
        float s = MathHelper.clamp(swingProgress, 0f, 1f);
        float arc = MathHelper.sin(s * MathHelper.PI);
        float ease = s * s * (3f - 2f * s);
        float angle = ease * 360f;

        // Предмет уходит вперёд и чуть наклоняется к экрану: так вращение выглядит объёмным.
        matrices.translate(side * 0.10f * arc, -0.04f * arc, -0.40f * arc);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-28f * arc));
        switch (Config.swingMode) {
            case 1 -> matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * angle));
            case 2 -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-angle));
            default -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * angle));
        }
    }
}
