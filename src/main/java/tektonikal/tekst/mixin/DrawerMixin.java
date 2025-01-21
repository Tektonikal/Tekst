package tektonikal.tekst.mixin;

import net.caffeinemc.mods.sodium.api.math.MatrixHelper;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.client.render.vertex.VertexConsumerUtils;
import net.minecraft.client.font.*;
import net.minecraft.client.render.*;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.Style;
import net.minecraft.text.TextColor;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tektonikal.tekst.GlyphVertexNoTexture;
import tektonikal.tekst.RectangleBuilder;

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

    @Shadow
    @Final
    TextRenderer field_24240;
    @Shadow
    @Final
    private float red;
    @Shadow
    @Final
    private float green;
    @Shadow
    @Final
    private float blue;
    @Shadow
    @Final
    VertexConsumerProvider vertexConsumers;
    @Shadow
    @Final
    private TextRenderer.TextLayerType layerType;
    @Shadow
    @Final
    private float alpha;
    @Shadow
    @Nullable
    private List<GlyphRenderer.Rectangle> rectangles;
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

    @Inject(method = "accept", at = @At("HEAD"), cancellable = true)
    public void oughh(int i, Style style, int j, CallbackInfoReturnable<Boolean> cir) {
        cir.cancel();
        FontStorage fontStorage = field_24240.getFontStorage(style.getFont());
        if (j == 32) {
            this.x += fontStorage.getGlyph(32, field_24240.validateAdvance).getAdvance(false);
            cir.setReturnValue(true);
            return;
        }
        Glyph glyph = fontStorage.getGlyph(j, field_24240.validateAdvance);
        GlyphRenderer glyphRenderer = style.isObfuscated() ? fontStorage.getObfuscatedGlyphRenderer(glyph) : fontStorage.getGlyphRenderer(j);
        boolean bl = style.isBold();
        float f = this.alpha;
        TextColor textColor = style.getColor();
        float g;
        float h;
        float l;
        if (textColor != null) {
            int k = textColor.getRgb();
            g = (float) (k >> 16 & 255) / 255.0F;
            h = (float) (k >> 8 & 255) / 255.0F;
            l = (float) (k & 255) / 255.0F;
        } else {
            g = this.red;
            h = this.green;
            l = this.blue;
        }

        float m;
        if (!(glyphRenderer instanceof EmptyGlyphRenderer)) {
            m = bl ? glyph.getBoldOffset() : 0.0F;
            VertexConsumer vertexConsumer = this.vertexConsumers.getBuffer(glyphRenderer.getLayer(this.layerType));
            if (shadow) {
                field_24240.drawGlyph(glyphRenderer, bl, style.isItalic(), m, this.x + 1, this.y + 1, this.matrix, vertexConsumer, g * 0.25F, h * 0.25F, l * 0.25F, f, this.light);
            }
            field_24240.drawGlyph(glyphRenderer, bl, style.isItalic(), m, this.x, this.y, this.matrix, vertexConsumer, g, h, l, f, this.light);
        }

        m = glyph.getAdvance(bl);
        if (!pastUnderline) {
            if (style.isUnderlined()) {
                uR = new RectangleBuilder(this.x - 1, this.y + 9, g, h, l, f, 0.04F);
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
                sR = new RectangleBuilder(this.x - 1, this.y + 4.5F, g, h, l, f, 0.04F);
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

        this.x += m;
        cir.setReturnValue(true);
    }

    @Inject(method = "drawLayer", at = @At(value = "HEAD"), cancellable = true)
    private void oughhhhhhhhhh(int underlineColor, float x, CallbackInfoReturnable<Float> cir) {
        cir.cancel();
        if (uR != null && uR.building) {
            addRectangle(uR.end(endX, this.y + 8));
        }
        if (sR != null && sR.building) {
            addRectangle(sR.end(endX, this.y + 3.5F));
        }
        if (underlineColor != 0) {
            float f = (float) (underlineColor >> 24 & 255) / 255.0F;
            float g = (float) (underlineColor >> 16 & 255) / 255.0F;
            float h = (float) (underlineColor >> 8 & 255) / 255.0F;
            float i = (float) (underlineColor & 255) / 255.0F;
            this.addRectangle(new GlyphRenderer.Rectangle(x - 1.0F, this.y + 9.0F, this.x + 1.0F, this.y - 1.0F, 0.04F, g, h, i, f));
        }

        if (this.rectangles != null) {
            VertexConsumer vc = this.vertexConsumers.getBuffer(RenderLayer.getTextBackground());
            VertexBufferWriter writer = VertexConsumerUtils.convertOrLog(vc);
            for (GlyphRenderer.Rectangle rectangle : this.rectangles) {
                renderQuad(writer, rectangle);
            }
        }
        cir.setReturnValue(this.x);
    }

    @ModifyConstant(method = "<init>", constant = @Constant(floatValue = 0.25F))
    private float oughhh(float value) {
        return 1;
    }

    @Unique
    private void renderQuad(VertexBufferWriter vc, GlyphRenderer.Rectangle r) {
        if (vc == null) {
            return;
        }

        int color = ColorARGB.toABGR(ColorARGB.pack((int) ((r.red) * 255), (int) ((r.green) * 255), (int) ((r.blue) * 255), Math.abs((int) (r.alpha * 255))));

        try (MemoryStack stack = MemoryStack.stackPush()) {
            long buffer = stack.nmalloc((shadow ? 8 : 4) * GlyphVertexNoTexture.STRIDE);
            long ptr = buffer;

            write(ptr, matrix, r.minX, r.minY, r.zIndex, color, light);
            ptr += GlyphVertexNoTexture.STRIDE;

            write(ptr, matrix, r.maxX, r.minY, r.zIndex, color, light);
            ptr += GlyphVertexNoTexture.STRIDE;

            write(ptr, matrix, r.maxX, r.maxY, r.zIndex, color, light);
            ptr += GlyphVertexNoTexture.STRIDE;

            write(ptr, matrix, r.minX, r.maxY, r.zIndex, color, light);
            ptr += GlyphVertexNoTexture.STRIDE;
            if (shadow) {
                color = ColorARGB.mulRGB(color, 0.25F);
                write(ptr, matrix, r.minX + 1, r.minY + 1, r.zIndex - 0.03F, color, light);
                ptr += GlyphVertexNoTexture.STRIDE;

                write(ptr, matrix, r.maxX + 1, r.minY + 1, r.zIndex - 0.03F, color, light);
                ptr += GlyphVertexNoTexture.STRIDE;

                write(ptr, matrix, r.maxX + 1, r.maxY + 1, r.zIndex - 0.03F, color, light);
                ptr += GlyphVertexNoTexture.STRIDE;

                write(ptr, matrix, r.minX + 1, r.maxY + 1, r.zIndex - 0.03F, color, light);
                ptr += GlyphVertexNoTexture.STRIDE;
            }
            vc.push(stack, buffer, (shadow ? 8 : 4), GlyphVertexNoTexture.FORMAT);
        }
    }

    @Unique
    private static void write(long buffer, Matrix4f matrix, float x, float y, float z, int color, int light) {
        float x2 = MatrixHelper.transformPositionX(matrix, x, y, z);
        float y2 = MatrixHelper.transformPositionY(matrix, x, y, z);
        float z2 = MatrixHelper.transformPositionZ(matrix, x, y, z);

        GlyphVertexNoTexture.put(buffer, x2, y2, z2, color, light);
    }
}
