package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.api.Parts.PartsType;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class FittingExchangeTests {
    @GameTest(template = "shelter/touring_car")
    public static void weaponSwapPreviewsAndReturnsOldPart(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        Inventory bag = player.getInventory();
        PartsType slot = PartsType.BATTLE;
        bag.selected = 0;
        bag.setItem(0, new ItemStack(ZombieKitItems.KNIFE.get()));
        bag.setItem(1, new ItemStack(ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS.get()));
        test.assertTrue(slot.exchange(player, 1, true), "Could not install the initial weapon part");
        test.assertTrue(!slot.exchange(player, 1, true), "An empty source was treated as removal");
        test.assertTrue(!slot.exchange(player, 0, true), "The selected weapon was accepted as its own source");
        bag.setItem(1, new ItemStack(ZombieKitItems.ADVANCED_FREEZING_BATTLE_PARTS.get()));
        test.assertTrue(!slot.exchange(player, 1, true), "The weapon accepted an incompatible part level");
        test.assertTrue(bag.getItem(1).is(ZombieKitItems.ADVANCED_FREEZING_BATTLE_PARTS.get()),
                "A rejected exchange consumed the candidate");

        for (int i = 1; i < bag.items.size(); i++) bag.setItem(i, new ItemStack(Items.STONE, 64));
        bag.setItem(1, new ItemStack(ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS.get()));
        test.assertTrue(!slot.exchange(player, -1, true), "A full inventory accepted weapon part removal");
        test.assertTrue(slot.exchange(player, 1, false), "Preview did not account for the freed source slot");
        test.assertTrue(slot.installed(player.getMainHandItem()).is(ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS.get())
                        && bag.getItem(1).is(ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS.get()),
                "Preview changed the equipped weapon or inventory");
        test.assertTrue(slot.exchange(player, 1, true), "Full-inventory weapon swap failed");
        test.assertTrue(slot.installed(player.getMainHandItem()).is(ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS.get())
                        && bag.getItem(1).is(ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS.get()),
                "Weapon swap did not install the new part and return the old one");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void armorRemovalPreviewPreservesNestedState(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        Inventory bag = player.getInventory();
        bag.selected = 0;
        EquipmentSlot root = EquipmentSlot.CHEST;
        ArmorLoadout.Path vest = new ArmorLoadout.Path(root, List.of(ArmorSlot.VEST.slotId()));
        ArmorLoadout.Path platePath = new ArmorLoadout.Path(root, List.of(ArmorSlot.VEST.slotId(), ArmorSlot.PLATE.slotId()));
        player.setItemSlot(root, new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get()));
        bag.setItem(0, new ItemStack(ZombieKitItems.PLATE_CARRIER.get()));
        test.assertTrue(ArmorLoadout.exchange(player, vest, 0, true), "Armor refused a candidate from the selected hotbar slot");
        ItemStack plate = new ItemStack(ZombieKitItems.SPECIAL_STEEL_PLATE.get());
        plate.setDamageValue(9);
        bag.setItem(0, plate);
        test.assertTrue(ArmorLoadout.exchange(player, platePath, 0, true), "Could not install a worn plate");
        ItemStack equipped = player.getItemBySlot(root).copy();

        test.assertTrue(ArmorLoadout.exchange(player, vest, -1, false), "Armor removal preview failed");
        test.assertTrue(ItemStack.matches(equipped, player.getItemBySlot(root)) && bag.getItem(0).isEmpty(),
                "Armor preview modified the nested loadout or inventory");
        test.assertTrue(ArmorLoadout.exchange(player, vest, -1, true), "Could not detach the carrier");
        ItemStack returnedPlate = ArmorLoadout.child(bag.getItem(0), ArmorSlot.PLATE.slotId());
        test.assertTrue(returnedPlate.is(ZombieKitItems.SPECIAL_STEEL_PLATE.get()) && returnedPlate.getDamageValue() == 9
                        && ArmorLoadout.child(player.getItemBySlot(root), ArmorSlot.VEST.slotId()).isEmpty(),
                "Detaching the carrier did not preserve the worn plate or clear its old slot");
        test.succeed();
    }
}
