package tektonikal.tekst;

import net.caffeinemc.mods.sodium.api.vertex.attributes.common.ColorAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.LightAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.PositionAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.TextureAttribute;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

public final class GlyphVertexNoTexture {
    public static final VertexFormat FORMAT;
    public static final int STRIDE = 20;

    public static void put(long ptr, float x, float y, float z, int color, int light) {
        PositionAttribute.put(ptr, x, y, z);
        ColorAttribute.set(ptr + 12L, color);
        LightAttribute.set(ptr + 16L, light);
    }

    static {
        FORMAT = VertexFormats.POSITION_COLOR_LIGHT;
    }
}
