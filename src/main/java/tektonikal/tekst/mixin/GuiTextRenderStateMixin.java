package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import tektonikal.tekst.Tekst;
import tektonikal.tekst.TextCache;
import tektonikal.tekst.TextData;

@Mixin(GuiTextRenderState.class)
public abstract class GuiTextRenderStateMixin {
    @Shadow
    private Font.@Nullable PreparedText preparedText;

    //? if >= 1.21.11 {
    @WrapOperation(method = "ensurePrepared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"))
    private Font.PreparedText tekst$rememberedPrepared(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background, Operation<Font.PreparedText> original) {
        return TextCache.prepare(font, text, x, y, color, shadow, includeEmpty, background, original);
    }
    //?} else {
    /*@WrapOperation(method = "ensurePrepared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;"))
    private Font.PreparedText tekst$rememberedPrepared(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow, int background, Operation<Font.PreparedText> original) {
        return TextCache.prepare(font, text, x, y, color, shadow, false, background, original);
    }
    *///?}

    @WrapOperation(method = "ensurePrepared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font$PreparedText;bounds()Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    private ScreenRectangle tekst$cachedBounds(Font.PreparedText prepared, Operation<ScreenRectangle> original) {
        return Tekst.enabled && (Object) prepared instanceof TextData.Holder holder ? holder.tekst$data().bounds(prepared, original) : original.call(prepared);
    }

    //? if >= 1.21.11 {
    @WrapOperation(method = "ensurePrepared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/navigation/ScreenRectangle;transformMaxBounds(Lorg/joml/Matrix3x2fc;)Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    private ScreenRectangle tekst$cachedTransformedBounds(ScreenRectangle bounds, Matrix3x2fc pose, Operation<ScreenRectangle> original) {
    //?} else {
    /*@WrapOperation(method = "ensurePrepared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/navigation/ScreenRectangle;transformMaxBounds(Lorg/joml/Matrix3x2f;)Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    private ScreenRectangle tekst$cachedTransformedBounds(ScreenRectangle bounds, Matrix3x2f pose, Operation<ScreenRectangle> original) {
    *///?}
        return Tekst.enabled && (Object) this.preparedText instanceof TextData.Holder holder ? holder.tekst$data().transformedBounds(bounds, pose, original)
                : original.call(bounds, pose);
    }
}
