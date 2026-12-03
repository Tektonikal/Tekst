package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tektonikal.tekst.Tekst;
import tektonikal.tekst.TextCache;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin {
    @WrapOperation(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/locale/Language;getVisualOrder(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;"))
    private FormattedCharSequence tekst$cachedOrder(Language language, FormattedText text, Operation<FormattedCharSequence> original, @Local(argsOnly = true) String str) {
        return Tekst.enabled ? TextCache.visualOrder(str, language, text, original) : original.call(language, text);
    }
}
