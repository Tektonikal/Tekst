plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.3"

val renderpearlRenames = mapOf(
    "renderpearl.api.textures.FilterMode" to "blaze3d.textures.FilterMode",
    "renderpearl.api.textures.GpuTexture" to "blaze3d.textures.GpuTexture",
    "renderpearl.api.textures.GpuTextureView" to "blaze3d.textures.GpuTextureView",
)
val blaze3dReturns = mapOf(
    "renderpearl.api.pipeline.RenderPipeline" to "blaze3d.pipeline.RenderPipeline",
    "renderpearl.api.vertex.VertexFormat" to "blaze3d.vertex.VertexFormat",
)

stonecutter parameters {
    replacements {
        string(eval(current.version, "< 26.1")) {
            replace("net.minecraft.client.renderer.state.gui.", "net.minecraft.client.gui.render.state.")
            replace("net/minecraft/client/renderer/state/gui/", "net/minecraft/client/gui/render/state/")
            replace("GuiGraphicsExtractor", "GuiGraphics/*Extractor*/")
            replace("\"text(L", "\"drawString(L")
            replace("void text(Font", "void drawString(Font")
            replace("this.text(font", "this.drawString(font")
            replace("graphics.text(", "graphics.drawString(")
            replace("ScreenEvents.afterExtract", "ScreenEvents.afterRender")
            replace("addGlyphToCurrentLayer", "submitGlyphToCurrentLayer")
            replace("gameRenderer.lightmap()", "gameRenderer.lightTexture().getTextureView()")
        }
        string(eval(current.version, "< 1.21.11")) {
            replace("Identifier", "ResourceLocation")
            replace("setOverlayVisible", "setF3Visible")
            replace("TextRenderable.@Nullable Styled", "@Nullable TextRenderable/*Styled*/")
            replace("TextRenderable.Styled", "TextRenderable/*Styled*/")
        }
        string(eval(current.version, "< 26.3")) {
            for ((new, old) in renderpearlRenames) {
                replace("com.mojang.$new", "com.mojang.$old")
                replace("com/mojang/${new.replace('.', '/')}", "com/mojang/${old.replace('.', '/')}")
            }
        }
        string(current.version != "26.3") {
            for ((new, old) in blaze3dReturns) {
                replace("com.mojang.$new", "com.mojang.$old")
                replace("com/mojang/${new.replace('.', '/')}", "com/mojang/${old.replace('.', '/')}")
            }
        }
    }
}
