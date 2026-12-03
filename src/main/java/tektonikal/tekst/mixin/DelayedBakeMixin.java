package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.UnbakedGlyph;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tektonikal.tekst.GlyphBaker;

@Mixin(targets = "net.minecraft.client.gui.font.FontSet$DelayedBake")
public abstract class DelayedBakeMixin {
    @WrapOperation(method = "get()Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/UnbakedGlyph;bake(Lcom/mojang/blaze3d/font/UnbakedGlyph$Stitcher;)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;"))
    private BakedGlyph tekst$rememberSource(UnbakedGlyph unbaked, UnbakedGlyph.Stitcher stitcher, Operation<BakedGlyph> original) {
        BakedGlyph baked = original.call(unbaked, stitcher);
        if (baked instanceof GlyphBaker.Baked holder && (Object) unbaked instanceof GlyphBaker.PixelSource source && baked != stitcher.getMissing()) {
            holder.tekst$source(source, null, stitcher, true);
        }
        return baked;
    }
}
