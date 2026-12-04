package tektonikal.tekst;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

public final class TekstConfig extends Config {
    public static final TekstConfig INSTANCE = new TekstConfig();

    @MasterToggle
    public boolean enabled = true;

    @Switch(title = "String Quads", description = "Join strings of glyphs into a single quad. Turn off if issues arise.")
    public boolean stringQuads = true;

    private TekstConfig() {
        super("tekst.json", "assets/tekst/icon.png", "Tekst", Category.PERFORMANCE);
    }
}
