package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.GlyphRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.Style;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(targets = "net.minecraft.client.font.TextRenderer$Drawer")
public abstract class DrawerMixin implements CharacterVisitor {

    @Shadow
    @Final
    private boolean shadow;

    @Shadow
    float x;

    @Shadow
    float y;

    @Shadow
    @Final
    private Matrix4f matrix;

    @Shadow
    @Final
    private int light;

    @Inject(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;drawGlyph(Lnet/minecraft/client/font/GlyphRenderer;ZZFFFLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumer;FFFFI)V", shift = At.Shift.BEFORE))
    public void ough(int i, Style style, int j, CallbackInfoReturnable<Boolean> cir, @Local GlyphRenderer glyphRenderer, @Local boolean bl, @Local(ordinal = 0) float g, @Local(ordinal = 1) float h, @Local(ordinal = 2) float l, @Local(ordinal = 3) float f, @Local(ordinal = 4) float m, @Local(ordinal = 4) float n, @Local VertexConsumer vertexConsumer) {
        if (shadow) {
            MinecraftClient.getInstance().textRenderer.drawGlyph(glyphRenderer, bl, style.isItalic(), m, this.x + n + 1, this.y + n + 1, this.matrix, vertexConsumer, g * 0.25F, h * 0.25F, l * 0.25F, f, this.light);
        }
    }
    @ModifyVariable(method = "accept", at = @At(value = "STORE"), ordinal = 5)
    public float oughhhh(float value) {
        return 0;
    }

    @ModifyConstant(method = "<init>", constant = @Constant(floatValue = 0.25F))
    private float oughhh(float value) {
        return 1;
    }
    @ModifyArgs(method = "drawLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/GlyphRenderer;drawRectangle(Lnet/minecraft/client/font/GlyphRenderer$Rectangle;Lorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumer;I)V"))
    private void oughhhhhhhhhh(Args args) {
        if (shadow) {
            args.set(3, -(int) args.get(3));
        }
    }
        @ModifyArgs(method = "drawLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/GlyphRenderer$Rectangle;<init>(FFFFFFFFF)V"))
    public void oughhhhhh(Args args){
        args.set(8, -(float)args.get(8));
    }
}
