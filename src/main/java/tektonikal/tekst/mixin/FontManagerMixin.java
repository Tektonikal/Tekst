package tektonikal.tekst.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tektonikal.tekst.Tekst;
import tektonikal.tekst.TextCache;

@Mixin(FontManager.class)
public abstract class FontManagerMixin {
    @Inject(method = {"apply", "updateOptions"}, at = @At("TAIL"))
    private void tekst$forgetPrepared(CallbackInfo ci) {
        TextCache.clear();
    }

    @Inject(method = "apply", at = @At("HEAD"))
    private void tekst$checkTextShaders(CallbackInfo ci) {
        Tekst.checkTextShaders(Minecraft.getInstance().getResourceManager());
    }
}
