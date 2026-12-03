package tektonikal.tekst.mixin;

import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tektonikal.tekst.TextCache;

@Mixin(FontManager.class)
public abstract class FontManagerMixin {
    @Inject(method = {"apply", "updateOptions"}, at = @At("TAIL"))
    private void tekst$forgetPrepared(CallbackInfo ci) {
        TextCache.clear();
    }
}
