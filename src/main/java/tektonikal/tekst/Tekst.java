package tektonikal.tekst;

//? if >=26.3
import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?} else
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.IOException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;

public class Tekst implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("Tekst");

	public static boolean enabled = true, stringQuads = true;
	private static TekstConfig config;

	private static final boolean SCIOPHOBIA = FabricLoader.getInstance().isModLoaded("sciophobia");

	public static long frameNanos;
	public static int frames;
	public static int epoch;
	public static boolean bakeTextColors = sciophobiaIsDefault();
	private static int ticks;

	private static boolean sciophobiaIsDefault() {
		try {
			return !SCIOPHOBIA || SciophobiaSettings.isDefault();
		} catch (LinkageError e) {
			return false;
		}
	}

	private static final class SciophobiaSettings {
		static boolean isDefault() {
			//? if >=26.1 {
			var config = dev.microcontrollers.sciophobia.Sciophobia.CONFIG;
			return !(config.isHidden() || config.isAlternate() || config.isFull() || config.isForced());
			//?} else if >=1.21.11 {
            /*var config = dev.microcontrollers.sciophobia.config.SciophobiaConfig.CONFIG.instance();
            return !(config.removeShadows || config.forceShadows || config.alternateShadows || config.fullShadow);
            *///?} else {
            /*var config = dev.microcontrollers.sciophobia.config.SciophobiaConfig.CONFIG.instance();
            return !(config.removeShadows || config.forceShadows || config.alternateShadows);
            *///?}
		}
	}

	// 26.2: `#moj_import <id>` 26.3: `#include <id>`
	public static final Pattern INCLUDE = Pattern.compile("#\\s*(?:moj_import|include)\\s*[<\"]([^>\"]+)[>\"]");
	private static boolean vanillaTextShaders = true, sciophobiaDefault = bakeTextColors;

	// text pipelines use the same thing
	public static List<Identifier> textShaderFiles() {
		//? if >=26.4 {
		/*Identifier vertex = GuiPipeline.TEXT.pipeline().getShaders().get(ShaderType.VERTEX), fragment = GuiPipeline.TEXT.pipeline().getShaders().get(ShaderType.FRAGMENT);
		*///?} else if >=26.3 {
		Identifier vertex = RenderPipelines.TEXT.getShaders().get(ShaderType.VERTEX), fragment = RenderPipelines.TEXT.getShaders().get(ShaderType.FRAGMENT);
		//?} else
		/*Identifier vertex = RenderPipelines.TEXT.getVertexShader(), fragment = RenderPipelines.TEXT.getFragmentShader();*/
		return List.of(vertex.withPath(path -> "shaders/" + path + ".vsh"), fragment.withPath(path -> "shaders/" + path + ".fsh"));
	}

	public static void checkTextShaders(ResourceManager resources) {
		vanillaTextShaders = textShaderFiles().stream().allMatch(file -> fromVanilla(resources, file));
		bakeTextColors = sciophobiaDefault && vanillaTextShaders;
	}

	//check only vanilla
	private static boolean fromVanilla(ResourceManager resources, Identifier file) {
		Resource resource = resources.getResource(file).orElse(null);
		if (resource == null) {
			return true;
		}
		if (!resource.sourcePackId().equals("vanilla")) {
			return false;
		}
		try (InputStream in = resource.open()) {
			Matcher include = INCLUDE.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			while (include.find()) {
				Identifier id = Identifier.tryParse(include.group(1));
				if (id != null && !fromVanilla(resources, id.withPrefix("shaders/include/"))) {
					return false;
				}
			}
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	public static void nextFrame() {
		frames++;
		frameNanos = System.nanoTime();
		TextCache.nextFrame();
	}

	private static boolean set(boolean shadows) {
		boolean on = config == null || config.enabled;
		boolean quads = on && (config == null || config.stringQuads);
		if (on == enabled && quads == stringQuads && shadows == bakeTextColors) {
			return false;
		}
		enabled = on;
		stringQuads = quads;
		bakeTextColors = shadows;
		return true;
	}

	@Override
	public void onInitializeClient() {
		try {
			config = TekstConfig.INSTANCE;
			config.preload();
		} catch (RuntimeException | LinkageError e) {
			LOGGER.warn("Settings page unavailable, using defaults", e);
			config = null;
		}
		set(bakeTextColors);
		if (!enabled) {
			LOGGER.info("Turned off");
		}
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			if (/*? if >=26.2 {*/minecraft.gui.overlay()/*?} else {*//*minecraft.getOverlay()*//*?}*/ != null) {
				return;
			}
			GlyphBaker.tick();
			boolean was = enabled;
			if (++ticks % 20 == 0) {
				sciophobiaDefault = sciophobiaIsDefault();
			}
			if (set(sciophobiaDefault && vanillaTextShaders)) {
				if (was != enabled) {
					LOGGER.info("Turned {}", enabled ? "on" : "off");
				}
				minecraft.updateFontOptions();
			}
		});
	}
}
