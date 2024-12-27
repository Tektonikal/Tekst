package tektonikal.tekst;

import net.minecraft.client.font.GlyphRenderer;

public class RectangleBuilder {
    public boolean building;
    float startX;
    float startY;
    float zIndex;
    float red, green, blue, alpha;


    public RectangleBuilder(float startX, float startY, float red, float green, float blue, float alpha, float zIndex) {
        this.alpha = alpha;
        this.blue = blue;
        this.green = green;
        this.red = red;
        this.startX = startX;
        this.startY = startY;
        this.zIndex = zIndex;
        this.building = true;
    }

    public GlyphRenderer.Rectangle end(float endX, float endY) {
        if (building) {
            return new GlyphRenderer.Rectangle(startX, startY, endX, endY, zIndex, red, green, blue, alpha);
        } else {
            return null;
        }
    }
}
