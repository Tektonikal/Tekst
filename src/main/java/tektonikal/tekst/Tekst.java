package tektonikal.tekst;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Tekst implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("Tekst");

	public static boolean enabled = true, stringQuads = true;
	private static TekstConfig config;

	private static final boolean SCIOPHOBIA = FabricLoader.getInstance().isModLoaded("sciophobia");

	public static long frameNanos;
	public static int frames;
	public static int epoch;
	public static boolean vanillaShadows = sciophobiaIsDefault();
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

	public static void nextFrame() {
		frames++;
		frameNanos = System.nanoTime();
		TextCache.nextFrame();
	}

	private static boolean set(boolean shadows) {
		boolean on = config == null || !config.turnOff;
		boolean quads = on && (config == null || !config.stringQuadsOff);
		if (on == enabled && quads == stringQuads && shadows == vanillaShadows) {
			return false;
		}
		enabled = on;
		stringQuads = quads;
		vanillaShadows = shadows;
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
		set(vanillaShadows);
		if (!enabled) {
			LOGGER.info("Turned off");
		}
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			if (/*? if >=26.2 {*/minecraft.gui.overlay()/*?} else {*//*minecraft.getOverlay()*//*?}*/ != null) {
				return;
			}
			GlyphBaker.tick();
			boolean was = enabled;
			if (set(++ticks % 20 == 0 ? sciophobiaIsDefault() : vanillaShadows)) {
				if (was != enabled) {
					LOGGER.info("Turned {}", enabled ? "on" : "off");
				}
				minecraft.updateFontOptions();
			}
		});
	}
}
