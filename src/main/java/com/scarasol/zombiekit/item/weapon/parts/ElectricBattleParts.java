package com.scarasol.zombiekit.item.weapon.parts;

import com.scarasol.sona.util.SonaLottery;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ElectricBattleParts extends BattleParts {

    private final SonaLottery paralysis;

    public ElectricBattleParts(Properties properties, int partsLevel) {
        super(properties, partsLevel);
        paralysis = new SonaLottery(100, 35 + partsLevel * 5);
    }

    public boolean isFullyCharged(Player player) {
        return player.getAttackStrengthScale(0.5f) >= 1;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemstack, Level world, @NotNull List<Component> list, @NotNull TooltipFlag flag) {
        super.appendHoverText(itemstack, world, list, flag);
        list.add(Component.translatable("item.zombiekit.general_parts.description"));
        list.add(Component.translatable("item.zombiekit.electric_battle_parts.description_" + (getPartsLevel() + 1)));
    }

    @Override
    public void partsEffect(LivingEntity attacker, LivingEntity target, float damage) {
        float actualDamage;
        int partsLevel = getPartsLevel();
        if (partsLevel == 0)
            actualDamage = damage * 0.3f;
        else if (partsLevel == 1)
            actualDamage = damage * 0.4f;
        else
            actualDamage = damage * 0.45f;
        ElectricDischarge.release(attacker, target, actualDamage, partsLevel + 3, 6, 15 + partsLevel * 5, paralysis);
    }
}
