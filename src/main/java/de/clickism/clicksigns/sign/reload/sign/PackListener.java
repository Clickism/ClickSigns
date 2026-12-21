package de.clickism.clicksigns.sign.reload.sign;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.SignReloadListener;
import de.clickism.clicksigns.sign.template.Pack;
import net.minecraft.server.packs.resources.ResourceManager;

public class PackListener implements SignReloadListener {
    private static final String PACK_FILE = "pack.json";

    @Override
    public void onReload(ResourceManager manager) {
        SignRegistries.PACKS.clear();
        forEachResource(manager, "", PACK_FILE, (location, resource) -> {
            var pack = fromJsonOrNull(resource, Pack.class, location);
            if (pack == null) {
                ClickSigns.LOGGER.error(
                    "Failed to load pack from {}. Ignoring...",
                    location
                );
                return;
            }
            // Update namespace to match the resource location, as not needed to be specified in the pack.json
            var namespace = location.getNamespace();
            pack = new Pack(
                namespace,
                pack.name(),
                pack.description(),
                pack.version(),
                pack.author(),
                pack.icon()
            );
            // Check that the file name is exactly "pack.json"
            var path = location.getPath();
            if (!path.equals(fromRoot(PACK_FILE))) {
                ClickSigns.LOGGER.error(
                    "Pack file {} in must be located in 'signs/pack.json'. Ignoring...",
                    location
                );
            }
            SignRegistries.PACKS.put(namespace, pack);
        });
    }
}
