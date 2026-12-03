package tektonikal.tekst.mixin;

import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tektonikal.tekst.GlyphBaker;

@Mixin(FontSet.class)
public abstract class FontSetMixin {
    @Inject(method = "resetTextures", at = @At("HEAD"))
    private void tekst$atlasCleared(CallbackInfo ci) {
        GlyphBaker.clearQuadPages();
    }
}
