package com.scarasol.zombiekit.client.model;

import com.scarasol.zombiekit.ZombieKitMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderType;

import java.util.HashMap;
import java.util.Map;

public class DeviceStateTextures {
    private final ResourceLocation[] on = new ResourceLocation[5];
    private final ResourceLocation[] off = new ResourceLocation[5];
    private final Map<ResourceLocation, RenderType> glow = new HashMap<>();

    public DeviceStateTextures(String directory) {
        for (int bars = 0; bars < on.length; bars++) {
            on[bars] = new ResourceLocation(ZombieKitMod.MODID, directory + "/on_bars_" + bars + ".png");
            off[bars] = new ResourceLocation(ZombieKitMod.MODID, directory + "/off_bars_" + bars + ".png");
            registerGlow(on[bars]);
            if (bars > 0)
                registerGlow(off[bars]);
        }
    }

    private void registerGlow(ResourceLocation texture) {
        String path = texture.getPath();
        int split = path.lastIndexOf('/') + 1;
        ResourceLocation mask = texture.withPath(path.substring(0, split) + "glow/" + path.substring(split));
        glow.put(texture, RenderType.entityTranslucentEmissive(mask));
    }

    public RenderType getGlow(ResourceLocation texture) {
        return glow.get(texture);
    }

    public ResourceLocation get(boolean working, int bars) {
        return working ? on[bars] : off[bars];
    }
}
