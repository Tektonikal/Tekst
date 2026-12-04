package tektonikal.tekst;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

public final class TekstConfig extends Config {
    public static final TekstConfig INSTANCE = new TekstConfig();

    @Switch(title = "Turn Tekst off", description = "Disable any optimizations done by Tekst.")
    public boolean turnOff;

    @Switch(title = "Turn string quads off", description = "Disable strings of glyphs from being joined into a single quad if issues arise.")
    public boolean stringQuadsOff;

    private TekstConfig() {
        super("tekst.json", "assets/tekst/icon.png", "Tekst", Category.PERFORMANCE);
    }
}
