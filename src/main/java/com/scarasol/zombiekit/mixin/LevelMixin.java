package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.api.UvLampLevel;
import com.scarasol.zombiekit.manager.UvLampManager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Level.class)
public abstract class LevelMixin implements UvLampLevel {
    @Unique
    private final UvLampManager uvLampManager = new UvLampManager((Level) (Object) this);

    @Override
    public UvLampManager getUvLampManager() {
        return uvLampManager;
    }
}
