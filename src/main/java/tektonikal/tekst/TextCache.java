package tektonikal.tekst;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.polyfrost.polydium.api.PolydiumText;

import java.util.HashMap;

public final class TextCache {
    private static final int LIMIT = 8192;
    private static final HashMap<String, Order> orders = new HashMap<>();
    private static Language language;
    private static long lastSweep;

    public static final class Order implements FormattedCharSequence {
        private final FormattedCharSequence inner;
        private long used;
        private Font.PreparedText prepared;
        private Font font;
        private float x, y;
        private int color, background, epoch, generation;
        private boolean shadow, includeEmpty, trusted;

        private Order(FormattedCharSequence inner) {
            this.inner = inner;
        }

        @Override
        public boolean accept(FormattedCharSink sink) {
            return this.inner.accept(sink);
        }
    }

    public static void nextFrame() {
        if (Tekst.frameNanos - lastSweep > 1_000_000_000L) {
            long cutoff = lastSweep;
            orders.values().removeIf(order -> order.used < cutoff);
            TextData.sweep(cutoff);
            lastSweep = Tekst.frameNanos;
        }
    }

    public static void clear() {
        orders.clear();
        TextData.forget();
    }

    public static FormattedCharSequence visualOrder(String text, Language current, FormattedText formatted, Operation<FormattedCharSequence> original) {
        if (current != language) {
            language = current;
            orders.clear();
        }
        Order order = orders.get(text);
        if (order == null) {
            order = new Order(original.call(current, formatted));
            if (orders.size() < LIMIT) {
                orders.put(text, order);
            }
        }
        order.used = Tekst.frameNanos;
        return order;
    }

    public static Font.PreparedText prepare(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background, Operation<Font.PreparedText> original) {
        Font.PreparedText prepared = text instanceof Order order ? prepare(font, order, x, y, color, shadow, includeEmpty, background, original)
                : original.call(font, text, x, y, color, shadow, /*? if >= 1.21.11 {*/includeEmpty, /*?}*/background);
        if (Tekst.enabled) {
            TextData.place(prepared, font, text, x, y, color, shadow, includeEmpty, background);
        }
        return prepared;
    }

    private static Font.PreparedText prepare(Font font, Order order, float x, float y, int color, boolean shadow, boolean includeEmpty, int background, Operation<Font.PreparedText> original) {
        int generation = PolydiumText.generation();
        boolean same = order.prepared != null && order.font == font && order.x == x && order.y == y && order.color == color && order.background == background
                && order.shadow == shadow && order.includeEmpty == includeEmpty && order.epoch == Tekst.epoch && order.generation == generation;
        if (same && order.trusted) {
            return order.prepared;
        }
        Font.PreparedText prepared = original.call(font, order.inner, x, y, color, shadow, /*? if >= 1.21.11 {*/includeEmpty, /*?}*/background);
        order.trusted = same && prepared == order.prepared;
        order.prepared = prepared;
        order.font = font;
        order.x = x;
        order.y = y;
        order.color = color;
        order.background = background;
        order.shadow = shadow;
        order.includeEmpty = includeEmpty;
        order.epoch = Tekst.epoch;
        order.generation = generation;
        return prepared;
    }
}
