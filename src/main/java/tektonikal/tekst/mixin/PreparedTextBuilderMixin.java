package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import tektonikal.tekst.GlyphBaker;
import tektonikal.tekst.TextData;

@Mixin(targets = "net.minecraft.client.gui.Font$PreparedTextBuilder")
public abstract class PreparedTextBuilderMixin implements TextData.Holder {
    @Unique
    private TextData tekst$data;

    @Override
    public TextData tekst$data() {
        return this.tekst$data == null ? this.tekst$data = new TextData() : this.tekst$data;
    }

    //? if >= 1.21.11 {
    @WrapOperation(method = "accept(ILnet/minecraft/network/chat/Style;Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;createGlyph(FFIILnet/minecraft/network/chat/Style;FF)Lnet/minecraft/client/gui/font/TextRenderable$Styled;"))
    //?} else
    /*@WrapOperation(method = "accept(ILnet/minecraft/network/chat/Style;Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;createGlyph(FFIILnet/minecraft/network/chat/Style;FF)Lnet/minecraft/client/gui/font/TextRenderable;"))*/
    private TextRenderable.Styled tekst$useBakedVariant(BakedGlyph glyph, float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset, Operation<TextRenderable.Styled> original) {
        return GlyphBaker.create(glyph, x, y, color, shadowColor, style, boldOffset, shadowOffset, original);
    }
}
