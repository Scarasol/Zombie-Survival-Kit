package com.scarasol.zombiekit.client.screen;

import com.scarasol.zombiekit.item.api.Parts.PartsType;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.network.*;
import net.minecraft.world.entity.player.Player;

/** 弹窗操作的目标槽，预检和提交沿用各自宿主的规则。 */
interface FittingTarget {
    boolean canExchange(Player player, int source);
    void submit(Player player, int source);

    record Armor(ArmorLoadout.Path path) implements FittingTarget {
        public boolean canExchange(Player player, int source) { return ArmorLoadout.exchange(player, path, source, false); }
        public void submit(Player player, int source) {
            NetworkHandler.PACKET_HANDLER.sendToServer(ArmorAttachmentPacket.create(player, path, source, null));
        }
    }

    record Weapon(PartsType slot) implements FittingTarget {
        public boolean canExchange(Player player, int source) { return slot.exchange(player, source, false); }
        public void submit(Player player, int source) {
            NetworkHandler.PACKET_HANDLER.sendToServer(WeaponAttachmentPacket.create(player, slot, source));
        }
    }
}
