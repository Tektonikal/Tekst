package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.Glyph;
import net.minecraft.client.font.GlyphRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.Style;
import net.minecraft.text.TextColor;
import net.minecraft.util.math.ColorHelper;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import tektonikal.tekst.RectangleBuilder;

import java.awt.*;
import java.util.List;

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

    @Shadow
    protected abstract void addRectangle(GlyphRenderer.Rectangle rectangle);

    @Unique
    private boolean pastUnderline = false;
    @Unique
    private boolean pastStrikethrough = false;
    @Unique
    private float endX;
    @Unique
    public RectangleBuilder uR;
    @Unique
    public RectangleBuilder sR;

    @Inject(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;drawGlyph(Lnet/minecraft/client/font/GlyphRenderer;ZZFFFLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumer;FFFFI)V", shift = At.Shift.BEFORE))
    public void ough(int i, Style style, int j, CallbackInfoReturnable<Boolean> cir, @Local GlyphRenderer glyphRenderer, @Local boolean bl, @Local(ordinal = 0) float g, @Local(ordinal = 1) float h, @Local(ordinal = 2) float l, @Local(ordinal = 3) float f, @Local(ordinal = 4) float m, @Local(ordinal = 4) float n, @Local VertexConsumer vertexConsumer) {
        if (shadow) {
            MinecraftClient.getInstance().textRenderer.drawGlyph(glyphRenderer, bl, style.isItalic(), m, this.x + n + 1, this.y + n + 1, this.matrix, vertexConsumer, g * 0.25F, h * 0.25F, l * 0.25F, f, this.light);
        }
    }

    @Inject(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/text/Style;isUnderlined()Z"))
    public void oughhhh(int i, Style style, int j, CallbackInfoReturnable<Boolean> cir, @Local Glyph glyph, @Local boolean bl, @Local(ordinal = 0) float g, @Local(ordinal = 1) float h, @Local(ordinal = 2) float l, @Local(ordinal = 3) float f) {
        if (!pastUnderline) {
            if (style.isUnderlined()) {
                uR = new RectangleBuilder(this.x - 1, this.y + 9, g, h, l, f, 0.01F);
            }
        } else {
            if (style.isUnderlined()) {
                endX = this.x + glyph.getAdvance(bl);
            } else {
                if (uR != null && uR.building) {
                    addRectangle(uR.end(endX, this.y + 8));
                }
            }
        }
        if (!pastStrikethrough) {
            if (style.isStrikethrough()) {
                sR = new RectangleBuilder(this.x - 1, this.y + 4.5F, g, h, l, f, 0.01F);
            }
        } else {
            if (style.isStrikethrough()) {
                endX = this.x + glyph.getAdvance(bl);
            } else {
                if (sR != null && sR.building) {
                    addRectangle(sR.end(endX, this.y + 3.5F));
                }
            }
        }
        pastStrikethrough = style.isStrikethrough();
        pastUnderline = style.isUnderlined();
    }

    @Inject(method = "drawLayer", at = @At(value = "HEAD"))
    private void oughhhhhhhhhh(int underlineColor, float x, CallbackInfoReturnable<Float> cir) {
        if (uR != null && uR.building) {
            addRectangle(uR.end(endX, this.y + 8));
        }
        if (sR != null && sR.building) {
            addRectangle(sR.end(endX, this.y + 3.5F));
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
    public void oughhhhhh(Args args) {
        args.set(8, -(float) args.get(8));
    }

    @Redirect(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer$Drawer;addRectangle(Lnet/minecraft/client/font/GlyphRenderer$Rectangle;)V"))
    public void oughhhhhhh(TextRenderer.Drawer instance, GlyphRenderer.Rectangle rectangle) {
        //NOP
    }
}
