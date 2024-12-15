package tektonikal.tekst.mixin;

import net.minecraft.client.font.GlyphRenderer;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlyphRenderer.class)
public class GlyphRendererMixin {
    @Shadow
    @Final
    private float minU;

    @Shadow
    @Final
    private float maxU;

    @Shadow
    @Final
    private float minV;

    @Shadow
    @Final
    private float maxV;

    @Inject(method = "drawRectangle", at = @At(value = "HEAD"))
    public void ough(GlyphRenderer.Rectangle rectangle, Matrix4f matrix, VertexConsumer vertexConsumer, int light, CallbackInfo ci) {
        if (light < 0) {
            light = -light;
            vertexConsumer.vertex(matrix, rectangle.minX + 1, rectangle.minY + 1, rectangle.zIndex).color(rectangle.red * 0.25F, rectangle.green * 0.25F, rectangle.blue * 0.25F, rectangle.alpha).texture(this.minU, this.minV).light(light);
            vertexConsumer.vertex(matrix, rectangle.maxX + 1, rectangle.minY + 1, rectangle.zIndex).color(rectangle.red * 0.25F, rectangle.green * 0.25F, rectangle.blue * 0.25F, rectangle.alpha).texture(this.minU, this.maxV).light(light);
            vertexConsumer.vertex(matrix, rectangle.maxX + 1, rectangle.maxY + 1, rectangle.zIndex).color(rectangle.red * 0.25F, rectangle.green * 0.25F, rectangle.blue * 0.25F, rectangle.alpha).texture(this.maxU, this.maxV).light(light);
            vertexConsumer.vertex(matrix, rectangle.minX + 1, rectangle.maxY + 1, rectangle.zIndex).color(rectangle.red * 0.25F, rectangle.green * 0.25F, rectangle.blue * 0.25F, rectangle.alpha).texture(this.maxU, this.minV).light(light);
        }
    }
}
