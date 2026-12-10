package com.scarasol.zombiekit.test;

import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.scarasol.zombiekit.config.ArmorAttachmentConfig;
import com.scarasol.zombiekit.event.ArmorAttachmentEvents;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.init.ZombieKitTabs;
import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.attachment.ArmorImpact;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import com.scarasol.zombiekit.item.armor.attachment.AttachmentItem;
import com.scarasol.zombiekit.item.armor.attachment.GhillieCape;
import com.scarasol.zombiekit.network.ArmorAttachmentPacket;
import com.atsuishio.superbwarfare.entity.projectile.ProjectileEntity;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.TacHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
@Mod.EventBusSubscriber(modid = "zombiekit", bus = Mod.EventBusSubscriber.Bus.MOD)
public class ArmorAttachmentTests {
    private static final ResourceLocation ZERO_WEAR_ATTACHMENT = new ResourceLocation("zombiekit", "test_zero_wear_attachment");

    @SubscribeEvent
    public static void registerTestAttachment(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.ITEMS, ZERO_WEAR_ATTACHMENT, () ->
                new AttachmentItem(new Item.Properties().durability(10), ArmorSlot.VEST, List.of(), Set.of(), true,
                        (ArmorEffect.Damage) (wearer, source, stack, incoming) ->
                                source.is(DamageTypeTags.IS_PROJECTILE) && incoming >= 2));
    }

    @GameTest(template = "shelter/touring_car")
    public static void attachmentsCanBeCrafted(GameTestHelper test) {
        List<RegistryObject<Item>> attachments = List.of(
                ZombieKitItems.MAGAZINE_TORSO_GUARD, ZombieKitItems.MAGAZINE_UPPER_GUARD, ZombieKitItems.MAGAZINE_LOWER_GUARD,
                ZombieKitItems.LEATHER_TORSO_GUARD, ZombieKitItems.LEATHER_UPPER_GUARD, ZombieKitItems.LEATHER_LOWER_GUARD,
                ZombieKitItems.SPORTS_FACEGUARD, ZombieKitItems.SPORTS_TORSO_GUARD, ZombieKitItems.SPORTS_UPPER_GUARD,
                ZombieKitItems.SPORTS_LOWER_GUARD, ZombieKitItems.RIOT_VISOR, ZombieKitItems.RIOT_SUIT_TORSO_GUARD,
                ZombieKitItems.RIOT_ARM_GUARD, ZombieKitItems.RIOT_LEG_GUARD,
                ZombieKitItems.GHILLIE_CAPE, ZombieKitItems.HALF_RESPIRATOR, ZombieKitItems.HELMET_FLASHLIGHT,
                ZombieKitItems.NIGHT_OPTIC, ZombieKitItems.THERMAL_OPTIC,
                ZombieKitItems.PAPER_MACHE_PLATE, ZombieKitItems.CERAMIC_COMPOSITE_PLATE);
        ServerLevel level = test.getLevel();
        RecipeManager recipes = level.getRecipeManager();
        for (RegistryObject<Item> attachment : attachments) {
            ResourceLocation id = attachment.getId();
            ShapedRecipe recipe = recipes.byKey(id).filter(ShapedRecipe.class::isInstance)
                    .map(ShapedRecipe.class::cast).orElseThrow(() -> new AssertionError("Missing shaped recipe " + id));
            NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
            for (int row = 0; row < recipe.getHeight(); row++) {
                for (int column = 0; column < recipe.getWidth(); column++) {
                    ItemStack[] choices = recipe.getIngredients().get(row * recipe.getWidth() + column).getItems();
                    if (choices.length > 0) grid.set(row * 3 + column, choices[0].copy());
                }
            }
            CraftingContainer crafting = new TransientCraftingContainer(null, 3, 3, grid);
            CraftingRecipe match = recipes.getRecipeFor(RecipeType.CRAFTING, crafting, level)
                    .orElseThrow(() -> new AssertionError("No matching recipe for " + id));
            ItemStack result = match.assemble(crafting, level.registryAccess());
            test.assertTrue(match.getId().equals(id) && result.is(attachment.get()) && result.getCount() == 1,
                    "Wrong crafting result for " + id + ": " + result);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void armorAttachmentsAppearInPartsTab(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        CreativeModeTab.ItemDisplayParameters parameters =
                new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess());
        CreativeModeTab parts = ZombieKitTabs.TAB_ZOMBIEKIT_PARTS.get();
        CreativeModeTab combat = ZombieKitTabs.TAB_ZOMBIEKIT_COMBAT.get();
        parts.buildContents(parameters);
        combat.buildContents(parameters);
        for (RegistryObject<Item> entry : ZombieKitItems.REGISTRY.getEntries()) {
            if (!(entry.get() instanceof ArmorAttachment)) continue;
            ItemStack attachment = entry.get().getDefaultInstance();
            test.assertTrue(parts.contains(attachment) && !combat.contains(attachment),
                    entry.getId() + " should appear only in the parts tab");
        }
        test.assertTrue(parts.contains(ZombieKitItems.PRIMARY_LIGHT_WEIGHTED_GRIP.get().getDefaultInstance()),
                "The parts tab should still contain weapon attachments");
        List<String> order = parts.getDisplayItems().stream()
                .map(stack -> ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath()).toList();
        int slot = 9;
        for (String function : List.of("charging", "battle")) {
            for (String element : List.of("burning", "freezing", "electric")) {
                for (String tier : List.of("primary", "improved", "advanced")) {
                    String expected = tier + "_" + element + "_" + function + "_parts";
                    test.assertTrue(order.get(slot++).equals(expected), "Unexpected position for " + expected);
                }
            }
        }
        List<String> guards = List.of("magazine_torso_guard", "magazine_upper_guard", "magazine_lower_guard",
                "leather_torso_guard", "leather_upper_guard", "leather_lower_guard",
                "sports_faceguard", "sports_torso_guard", "sports_upper_guard", "sports_lower_guard",
                "riot_visor", "riot_suit_torso_guard", "riot_arm_guard", "riot_leg_guard");
        test.assertTrue(order.subList(slot, slot + guards.size()).equals(guards), "Armor sets should stay together in equipment order");
        test.assertTrue(combat.contains(ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance()),
                "The combat tab should still contain armor");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void attachmentsCanBeRepairedAtAnAnvil(GameTestHelper test) {
        Map<RegistryObject<Item>, Item> materials = Map.ofEntries(
                Map.entry(ZombieKitItems.MAGAZINE_TORSO_GUARD, Items.BOOK),
                Map.entry(ZombieKitItems.LEATHER_UPPER_GUARD, Items.LEATHER),
                Map.entry(ZombieKitItems.SPORTS_FACEGUARD, ZombieKitItems.IRON_WIRE.get()),
                Map.entry(ZombieKitItems.SPORTS_LOWER_GUARD, ZombieKitItems.PLASTICS.get()),
                Map.entry(ZombieKitItems.RIOT_VISOR, ZombieKitItems.ALUMINUM_INGOT.get()),
                Map.entry(ZombieKitItems.RIOT_ARM_GUARD, ZombieKitItems.ALUMINUM_INGOT.get()),
                Map.entry(ZombieKitItems.RIOT_SUIT_TORSO_GUARD, ZombieKitItems.SPECIAL_STEEL_SHEET.get()),
                Map.entry(ZombieKitItems.RIOT_LEG_GUARD, ZombieKitItems.SPECIAL_STEEL_SHEET.get()),
                Map.entry(ZombieKitItems.CORRECTIONS_STAB_VEST, ZombieKitItems.SPECIAL_STEEL_SHEET.get()),
                Map.entry(ZombieKitItems.PAPER_MACHE_PLATE, Items.PAPER),
                Map.entry(ZombieKitItems.WOVEN_BAMBOO_PLATE, Items.BAMBOO),
                Map.entry(ZombieKitItems.SHEET_IRON_PLATE, Items.IRON_INGOT),
                Map.entry(ZombieKitItems.SPECIAL_STEEL_PLATE, ZombieKitItems.SPECIAL_STEEL_SHEET.get()),
                Map.entry(ZombieKitItems.CERAMIC_COMPOSITE_PLATE, ZombieKitItems.SPECIAL_CERAMICS.get()));
        Player player = test.makeMockSurvivalPlayer();
        AnvilMenu anvil = new AnvilMenu(0, player.getInventory());
        for (Map.Entry<RegistryObject<Item>, Item> entry : materials.entrySet()) {
            RegistryObject<Item> attachment = entry.getKey();
            ItemStack worn = new ItemStack(attachment.get());
            int repairPerMaterial = worn.getMaxDamage() / 4;
            worn.setDamageValue(repairPerMaterial * 2);

            anvil.getSlot(0).set(worn);
            anvil.getSlot(1).set(new ItemStack(Items.DIRT));
            test.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "Wrong repair material accepted for " + attachment.getId());

            anvil.getSlot(1).set(new ItemStack(entry.getValue()));
            ItemStack output = anvil.getSlot(2).getItem();
            test.assertTrue(output.is(attachment.get()) && output.getDamageValue() == repairPerMaterial,
                    "Wrong anvil repair result for " + attachment.getId());
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void stabVestIsLootOnly(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        RegistryObject<Item> vest = ZombieKitItems.CORRECTIONS_STAB_VEST;
        test.assertTrue(level.getRecipeManager().byKey(vest.getId()).isEmpty(), "Stab vest recipe still exists");

        LootTable gear = level.getServer().getLootData().getLootTable(new ResourceLocation("zombiekit", "chests/gear"));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        for (long seed = 1; seed <= 32; seed++) {
            if (gear.getRandomItems(params, seed).stream().anyMatch(stack -> stack.is(vest.get()))) {
                test.succeed();
                return;
            }
        }
        test.fail("Gear loot did not generate a stab vest");
    }

    @GameTest(template = "shelter/touring_car")
    public static void ghillieCapeSmearing(GameTestHelper test) throws ReflectiveOperationException {
        FakePlayer player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "CapeTest"));
        ItemStack chest = ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get().getDefaultInstance();
        ItemStack cape = ZombieKitItems.GHILLIE_CAPE.get().getDefaultInstance();
        ArmorLoadout.Path path = new ArmorLoadout.Path(EquipmentSlot.CHEST, List.of(ArmorSlot.VEST.slotId()));
        ArmorLoadout.write(chest, path.slots(), cape);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        ArmorEffect.Action action = ((ArmorAttachment) cape.getItem()).getEffects(cape).stream()
                .filter(ArmorEffect.Action.class::isInstance).map(ArmorEffect.Action.class::cast).findFirst().orElseThrow();
        Method apply = ArmorAttachmentPacket.class.getDeclaredMethod("apply", net.minecraft.server.level.ServerPlayer.class);
        apply.setAccessible(true);
        apply.invoke(ArmorAttachmentPacket.create(player, path, -1, action.id()), player);
        test.assertTrue(!GhillieCape.isSmeared(ArmorLoadout.child(chest, ArmorSlot.VEST.slotId())),
                "Cape was smeared without rotten flesh");
        assertTooltipLine(test, List.of(action.unavailableText(cape)), "armor.zombiekit.cape_needs_rotten_flesh");

        player.getInventory().setItem(0, new ItemStack(Items.ROTTEN_FLESH, 2));
        test.assertTrue(action.state(player, cape) == ArmorEffect.Action.State.ENABLED, "Smearing should be available");
        apply.invoke(ArmorAttachmentPacket.create(player, path, -1, action.id()), player);
        ItemStack smeared = ArmorLoadout.child(chest, ArmorSlot.VEST.slotId());
        test.assertTrue(smeared.is(cape.getItem()) && GhillieCape.isSmeared(smeared)
                && player.getInventory().countItem(Items.ROTTEN_FLESH) == 1, "Smearing did not update the same cape and consume one flesh");
        apply.invoke(ArmorAttachmentPacket.create(player, path, -1, action.id()), player);
        test.assertTrue(player.getInventory().countItem(Items.ROTTEN_FLESH) == 1, "Repeated smearing consumed flesh");
        assertTooltipLine(test, List.of(action.unavailableText(smeared)), "armor.zombiekit.cape_smeared");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void ghillieCapeWashesOff(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        Player player = test.makeMockSurvivalPlayer();
        ItemStack chest = ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get().getDefaultInstance();
        ItemStack cape = ZombieKitItems.GHILLIE_CAPE.get().getDefaultInstance();
        cape.getOrCreateTag().putBoolean("Smeared", true);
        List<ResourceLocation> path = List.of(ArmorSlot.VEST.slotId());
        ArmorLoadout.write(chest, path, cape);
        player.setItemSlot(EquipmentSlot.CHEST, chest);

        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, test.absolutePos(new BlockPos(2, 0, 2))).above(2);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        BlockPos roof = pos.above(3);
        BlockState bottomState = level.getBlockState(pos);
        BlockState topState = level.getBlockState(pos.above());
        BlockState roofState = level.getBlockState(roof);
        float rain = level.getRainLevel(1);
        try {
            level.setRainLevel(0);
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            player.updateFluidHeightAndDoFluidPushing(state -> true);
            ArmorAttachmentEvents.tick(new LivingEvent.LivingTickEvent(player));
            test.assertTrue(GhillieCape.isSmeared(ArmorLoadout.child(chest, ArmorSlot.VEST.slotId())),
                    "Lower-body water washed the cape");

            level.setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
            player.updateFluidHeightAndDoFluidPushing(state -> true);
            ArmorAttachmentEvents.tick(new LivingEvent.LivingTickEvent(player));
            test.assertTrue(!GhillieCape.isSmeared(ArmorLoadout.child(chest, ArmorSlot.VEST.slotId())),
                    "Torso-depth water did not wash the cape");

            level.setBlockAndUpdate(pos, bottomState);
            level.setBlockAndUpdate(pos.above(), topState);
            Player rainPlayer = test.makeMockSurvivalPlayer();
            rainPlayer.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            rainPlayer.setItemSlot(EquipmentSlot.CHEST, chest);
            ArmorLoadout.write(chest, path, cape);
            level.setRainLevel(1);
            level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            ArmorAttachmentEvents.tick(new LivingEvent.LivingTickEvent(rainPlayer));
            test.assertTrue(GhillieCape.isSmeared(ArmorLoadout.child(chest, ArmorSlot.VEST.slotId())),
                    "Rain washed the cape under a roof");

            level.setBlockAndUpdate(roof, roofState);
            test.assertTrue(level.isRainingAt(pos.above()), "Expected exposed rain in the test biome");
            ArmorAttachmentEvents.tick(new LivingEvent.LivingTickEvent(rainPlayer));
            test.assertTrue(!GhillieCape.isSmeared(ArmorLoadout.child(chest, ArmorSlot.VEST.slotId())),
                    "Exposed rain did not wash the cape");
        } finally {
            level.setBlockAndUpdate(pos, bottomState);
            level.setBlockAndUpdate(pos.above(), topState);
            level.setBlockAndUpdate(roof, roofState);
            level.setRainLevel(rain);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void defaultWearStillProtectsHostWhenCalled(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        ItemStack chest = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
        ItemStack legs = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_LEGGINGS.get());
        List<ResourceLocation> path = List.of(ArmorSlot.VEST.slotId());
        ArmorLoadout.write(chest, path, new ItemStack(ForgeRegistries.ITEMS.getValue(ZERO_WEAR_ATTACHMENT)));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);

        Player attacker = test.makeMockSurvivalPlayer();
        DamageSource projectile = player.damageSources().trident(attacker, attacker);
        test.assertTrue(player.hurt(projectile, 1) && chest.getDamageValue() == 1, "An unmatched effect protected the host");
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(projectile, 4) && chest.getDamageValue() == 1, "A called effect did not protect its host");
        test.assertTrue(ArmorLoadout.child(chest, ArmorSlot.VEST.slotId()).getDamageValue() == 0,
                "The default formula should charge zero durability");
        test.assertTrue(legs.getDamageValue() == 2, "The attachment protected an unrelated armor piece");
        test.succeed();
    }

    @GameTest(template="shelter/touring_car")
    public static void camouflageConsumption(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        ItemStack chest = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
        ItemStack vest = new ItemStack(ZombieKitItems.PLATE_CARRIER.get());
        ArmorLoadout.write(chest,List.of(ArmorSlot.VEST.slotId()),vest);
        chest.setDamageValue(12);
        player.setItemSlot(EquipmentSlot.CHEST,chest);
        for (Camouflage paint : com.scarasol.zombiekit.item.armor.Camouflage.values()) {
            if (paint == com.scarasol.zombiekit.item.armor.Camouflage.STANDARD) continue;
            test.assertTrue(!paint.spray(player,EquipmentSlot.CHEST),"Applied color without dye");
            player.getInventory().setItem(0,new ItemStack(paint.dye(),2));
            test.assertTrue(!paint.spray(player,EquipmentSlot.HEAD),"Painted empty slot");
            test.assertTrue(paint.spray(player,EquipmentSlot.CHEST),"Failed to paint chest");
            test.assertTrue(!paint.spray(player,EquipmentSlot.CHEST) && paint.count(player)==1,"Repeat consumed dye");
        }
        Camouflage standard = com.scarasol.zombiekit.item.armor.Camouflage.STANDARD;
        player.getInventory().setItem(0,new ItemStack(standard.dye()));
        test.assertTrue(standard.spray(player,EquipmentSlot.CHEST) && standard.count(player)==0,"Standard reset failed");
        test.assertTrue(chest.getDamageValue()==12 && ItemStack.matches(vest,ArmorLoadout.child(chest,ArmorSlot.VEST.slotId())),"Paint changed equipment");
        test.succeed();
    }
    @GameTest(template="shelter/touring_car")
    public static void protectionAndBreakage(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        ItemStack host = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
        ItemStack vest = new ItemStack(ZombieKitItems.PLATE_CARRIER.get());
        ItemStack plate = new ItemStack(ZombieKitItems.SPECIAL_STEEL_PLATE.get());
        ArmorLoadout.write(vest,List.of(ArmorSlot.PLATE.slotId()),plate);
        ArmorLoadout.write(host,List.of(ArmorSlot.VEST.slotId()),vest);
        ArmorLoadout.write(host,List.of(ArmorSlot.ARMS.slotId()),new ItemStack(ZombieKitItems.RIOT_ARM_GUARD.get()));
        player.setItemSlot(EquipmentSlot.CHEST,host);
        LivingHurtEvent hit = new net.minecraftforge.event.entity.living.LivingHurtEvent(player,player.damageSources().trident(player,player),10);
        ArmorAttachmentEvents.hurt(hit);
        test.assertTrue(Math.abs(hit.getAmount()-3)<.001,"Projectile reduction was not applied");
        Multimap<Attribute, AttributeModifier> modifiers = host.getAttributeModifiers(EquipmentSlot.CHEST);
        test.assertTrue(modifiers.values().stream().anyMatch(m->m.getName().equals("Armor guard")),"Guard attribute missing");
        host.hurtAndBreak(host.getMaxDamage(),player,p->{});
        Optional<ItemStack> returned = player.getInventory().items.stream().filter(s->s.is(ZombieKitItems.PLATE_CARRIER.get())).findFirst();
        test.assertTrue(returned.isPresent(),"Carrier lost when the host broke");
        test.assertTrue(ArmorLoadout.child(returned.get(),ArmorSlot.PLATE.slotId()).getDamageValue()==3,"Plate wear was not preserved");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void plateWearAcrossHits(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipPlate(player, ZombieKitItems.SHEET_IRON_PLATE.get());
        DamageSource source = player.damageSources().trident(player, player);
        for (int i = 0; i < 4; i++) {
            LivingHurtEvent event = new net.minecraftforge.event.entity.living.LivingHurtEvent(player, source, 1);
            ArmorAttachmentEvents.hurt(event);
            test.assertTrue(event.getAmount() == 0, "A weak projectile should be completely absorbed");
            test.assertTrue(wornPlate(player).getDamageValue() == (i + 1) / 4, "Fractional wear was lost or rounded up");
        }
        LivingHurtEvent melee = new net.minecraftforge.event.entity.living.LivingHurtEvent(player,
                player.damageSources().playerAttack(player), 10);
        ArmorAttachmentEvents.hurt(melee);
        test.assertTrue(melee.getAmount() == 10 && wornPlate(player).getDamageValue() == 1, "Melee used the plate");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void sbwSplitDamageOverloadsPlate(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        Player shooter = test.makeMockSurvivalPlayer();
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        player.setHealth(100);
        equipPlate(player, ZombieKitItems.WOVEN_BAMBOO_PLATE.get());
        ProjectileEntity bullet = new ProjectileEntity(test.getLevel()).shooter(shooter).bypassArmorRate(0.5f).headShot(2);
        bullet.performDamage(player, 25, true);
        test.assertTrue(wornPlate(player).isEmpty(), "Both gunfire portions should overload the plate together");
        test.assertTrue(player.getHealth() > 50, "The breaking headshot should still get plate protection");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void sbwLethalFirstPortionStillOverloadsPlate(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipPlate(player, ZombieKitItems.WOVEN_BAMBOO_PLATE.get());
        ProjectileEntity bullet = new ProjectileEntity(test.getLevel()).shooter(test.makeMockSurvivalPlayer()).bypassArmorRate(0.5f);
        GameRules.BooleanValue keepInventory = test.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = keepInventory.get();
        try {
            keepInventory.set(true, test.getLevel().getServer());
            bullet.performDamage(player, 50, false);
            test.assertTrue(player.isDeadOrDying(), "The piercing portion should kill the target");
            test.assertTrue(wornPlate(player).isEmpty(), "A lethal first portion should still wear the plate for the whole impact");
        } finally {
            keepInventory.set(previous, test.getLevel().getServer());
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void plateWearOnHostBreak(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        Player attacker = test.makeMockSurvivalPlayer();
        equipPlate(player, ZombieKitItems.WOVEN_BAMBOO_PLATE.get());
        ItemStack host = player.getItemBySlot(EquipmentSlot.CHEST);
        RegistryAccess sources = test.getLevel().registryAccess();
        DamageSource normal = com.scarasol.zombiekit.init.ZombieKitDamageTypes.damageSource(sources,
                com.scarasol.zombiekit.init.ZombieKitDamageTypes.HEAVY_MACHINE_GUN, attacker, attacker);
        DamageSource piercing = com.scarasol.zombiekit.init.ZombieKitDamageTypes.damageSource(sources,
                com.scarasol.zombiekit.init.ZombieKitDamageTypes.HEAVY_MACHINE_GUN_BYPASS_ARMOR, attacker, attacker);
        ArmorImpact.resolve(player, normal, piercing, 25, 25, () -> {
            test.assertTrue(ArmorImpact.apply(player, normal, 25) == 21, "Expected normal reduction");
            host.hurtAndBreak(host.getMaxDamage(), player, entity -> {});
            test.assertTrue(ArmorImpact.apply(player, piercing, 25) == 25, "Expected unchanged piercing damage");
        });
        Optional<ItemStack> carrier = player.getInventory().items.stream().filter(s -> s.is(ZombieKitItems.PLATE_CARRIER.get())).findFirst();
        test.assertTrue(carrier.isPresent() && ArmorLoadout.child(carrier.get(), ArmorSlot.PLATE.slotId()).isEmpty(),
                "The carrier should be returned after the entire impact breaks its plate");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void meleeLeavesPlateIntact(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipPlate(player, ZombieKitItems.SPECIAL_STEEL_PLATE.get());
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);

        DamageSource attack = player.damageSources().playerAttack(test.makeMockSurvivalPlayer());
        test.assertTrue(player.hurt(attack, 9), "The melee hit should reach armor");
        test.assertTrue(wornPlate(player).getDamageValue() == 0 && chest.getDamageValue() == 2,
                "The chest should take its own melee wear when only a plate is equipped");

        ArmorLoadout.write(chest, List.of(ArmorSlot.ARMS.slotId()), new ItemStack(ZombieKitItems.RIOT_ARM_GUARD.get()));
        player.invulnerableTime = 0;
        player.setHealth(player.getMaxHealth());
        test.assertTrue(player.hurt(attack, 9), "The second melee hit should reach armor");
        test.assertTrue(wornPlate(player).getDamageValue() == 0 && chest.getDamageValue() == 2
                        && ArmorLoadout.child(chest, ArmorSlot.ARMS.slotId()).getDamageValue() == 2,
                "The arm guard should absorb melee wear with a plate installed");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void projectilePlateWearReplacesChestArmorWear(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        player.setHealth(100);
        equipPlate(player, ZombieKitItems.SPECIAL_STEEL_PLATE.get());
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        Player attacker = test.makeMockSurvivalPlayer();

        new ProjectileEntity(test.getLevel()).shooter(attacker).bypassArmorRate(0.5f).performDamage(player, 20, false);
        test.assertTrue(wornPlate(player).getDamageValue() == 20 && chest.getDamageValue() == 0,
                "Split gunfire should only charge the plate formula");

        DamageSource trident = player.damageSources().trident(attacker, attacker);
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(trident, 10) && wornPlate(player).getDamageValue() == 24 && chest.getDamageValue() == 0,
                "A single projectile should only charge the plate formula, including fractional wear");

        ItemStack plate = wornPlate(player);
        plate.setDamageValue(plate.getMaxDamage() - 1);
        ArmorLoadout.write(chest, List.of(ArmorSlot.VEST.slotId(), ArmorSlot.PLATE.slotId()), plate);
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(trident, 10) && wornPlate(player).isEmpty() && chest.getDamageValue() == 0,
                "The projectile that breaks the plate should still leave the chest undamaged");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void taczSplitDamageOverloadsPlate(GameTestHelper test) throws ReflectiveOperationException {
        Player player = test.makeMockSurvivalPlayer();
        Player shooter = test.makeMockSurvivalPlayer();
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        player.setHealth(100);
        equipPlate(player, ZombieKitItems.WOVEN_BAMBOO_PLATE.get());
        TestTaczBullet bullet = new TestTaczBullet(test);
        bullet.setOwner(shooter);
        setBulletField(bullet, "armorIgnore", 0.5f);
        setBulletField(bullet, "gunId", new ResourceLocation("tacz", "m107"));
        setBulletField(bullet, "gunDisplayId", new ResourceLocation("tacz", "m107"));
        bullet.hit(player);
        test.assertTrue(wornPlate(player).isEmpty(), "TaCZ should apply one overload across both damage calls");
        test.assertTrue(player.getHealth() > 50, "The breaking shot should still get plate protection");
        test.succeed();
    }

    private static void setBulletField(EntityKineticBullet bullet, String name, Object value) throws ReflectiveOperationException {
        Field field = EntityKineticBullet.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(bullet, value);
    }

    private static class TestTaczBullet extends EntityKineticBullet {
        TestTaczBullet(GameTestHelper test) {
            super(com.tacz.guns.init.ModEntities.BULLET.get(), test.getLevel());
        }

        @Override
        public float getDamage(Vec3 hit) {
            return 50;
        }

        void hit(Player player) {
            Vec3 hit = player.getEyePosition();
            onHitEntity(new TacHitResult(new EntityResult(player, hit, false)), hit, hit);
        }
    }

    @GameTest(template = "shelter/touring_car")
    public static void piercingPlateTooltipUsesConfig(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        ItemStack plate = new ItemStack(ZombieKitItems.CERAMIC_COMPOSITE_PLATE.get());
        ArmorAttachmentConfig.PlateReduction piercing = ArmorAttachmentConfig.CERAMIC_COMPOSITE_PLATE.piercing();
        assertTooltipLine(test, plate.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                "armor.zombiekit.tooltip.plate_normal", "4", "50", "13");
        assertTooltipLine(test, plate.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                "armor.zombiekit.tooltip.plate_piercing", "0", "0", "0");
        double flat = piercing.flat().get();
        double ratio = piercing.ratio().get();
        double cap = piercing.cap().get();
        try {
            piercing.flat().set(1.0);
            piercing.ratio().set(0.25);
            piercing.cap().set(4.0);
            assertTooltipLine(test, plate.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                    "armor.zombiekit.tooltip.plate_piercing", "1", "25", "4");
            equipPlate(player, plate.getItem());
            DamageSource source = com.scarasol.zombiekit.init.ZombieKitDamageTypes.damageSource(test.getLevel().registryAccess(),
                    com.scarasol.zombiekit.init.ZombieKitDamageTypes.HEAVY_MACHINE_GUN_BYPASS_ARMOR, player, player);
            LivingHurtEvent event = new net.minecraftforge.event.entity.living.LivingHurtEvent(player, source, 10);
            ArmorAttachmentEvents.hurt(event);
            test.assertTrue(event.getAmount() == 6.5f && wornPlate(player).getDamageValue() == 5,
                    "Configured piercing absorption should reduce both injury and plate wear");
        } finally {
            piercing.flat().set(flat);
            piercing.ratio().set(ratio);
            piercing.cap().set(cap);
        }
        test.succeed();
    }

    private static void equipPlate(Player player, Item plate) {
        ItemStack chest = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
        ItemStack carrier = new ItemStack(ZombieKitItems.PLATE_CARRIER.get());
        ArmorLoadout.write(carrier, List.of(ArmorSlot.PLATE.slotId()), new ItemStack(plate));
        ArmorLoadout.write(chest, List.of(ArmorSlot.VEST.slotId()), carrier);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
    }

    private static ItemStack wornPlate(Player player) {
        ItemStack carrier = ArmorLoadout.child(player.getItemBySlot(EquipmentSlot.CHEST), ArmorSlot.VEST.slotId());
        return ArmorLoadout.child(carrier, ArmorSlot.PLATE.slotId());
    }

    @GameTest(template = "shelter/touring_car")
    public static void guardBalance(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipGuards(player, Items.AIR, ZombieKitItems.MAGAZINE_TORSO_GUARD.get(),
                ZombieKitItems.MAGAZINE_UPPER_GUARD.get(), ZombieKitItems.MAGAZINE_LOWER_GUARD.get());
        assertProtection(test, player, 11, 4);
        assertBlockChance(test, player, 1.99f, 30);
        assertBlockChance(test, player, 2, 0);

        equipGuards(player, Items.AIR, ZombieKitItems.LEATHER_TORSO_GUARD.get(),
                ZombieKitItems.LEATHER_UPPER_GUARD.get(), ZombieKitItems.LEATHER_LOWER_GUARD.get());
        assertProtection(test, player, 14, 8);
        assertBlockChance(test, player, 2.99f, 45);
        assertBlockChance(test, player, 3, 12);
        assertBlockChance(test, player, 4, 12);
        assertBlockChance(test, player, 4.01f, 0);

        equipGuards(player, ZombieKitItems.SPORTS_FACEGUARD.get(), ZombieKitItems.SPORTS_TORSO_GUARD.get(),
                ZombieKitItems.SPORTS_UPPER_GUARD.get(), ZombieKitItems.SPORTS_LOWER_GUARD.get());
        assertProtection(test, player, 17, 14);
        assertBlockChance(test, player, 2.99f, 65);
        assertBlockChance(test, player, 3, 20);
        assertBlockChance(test, player, 5, 20);
        assertBlockChance(test, player, 5.01f, 0);

        equipGuards(player, ZombieKitItems.RIOT_VISOR.get(), ZombieKitItems.RIOT_SUIT_TORSO_GUARD.get(),
                ZombieKitItems.RIOT_ARM_GUARD.get(), ZombieKitItems.RIOT_LEG_GUARD.get());
        assertProtection(test, player, 25, 20);
        assertBlockChance(test, player, 3.99f, 100);
        assertBlockChance(test, player, 4, 30);
        assertBlockChance(test, player, 8, 30);
        assertBlockChance(test, player, 8.01f, 0);

        Item stabVest = ZombieKitItems.CORRECTIONS_STAB_VEST.get();
        equipGuards(player, Items.AIR, stabVest, Items.AIR, Items.AIR);
        assertProtection(test, player, 12, 4);
        assertBlockChance(test, player, 3.99f, 45);
        assertBlockChance(test, player, 4, 18);
        assertBlockChance(test, player, 8, 18);
        assertBlockChance(test, player, 8.01f, 0);
        test.assertTrue(stabVest.getDefaultInstance().getMaxDamage() == 620, "Wrong stab vest maximum durability");

        equipGuards(player, ZombieKitItems.RIOT_VISOR.get(), stabVest,
                ZombieKitItems.RIOT_ARM_GUARD.get(), ZombieKitItems.RIOT_LEG_GUARD.get());
        assertProtection(test, player, 23, 17);
        assertBlockChance(test, player, 3.99f, 100);
        assertBlockChance(test, player, 4, 37);
        assertBlockChance(test, player, 8, 37);
        assertBlockChance(test, player, 8.01f, 0);

        equipGuards(player, ZombieKitItems.RIOT_VISOR.get(), ZombieKitItems.SPORTS_TORSO_GUARD.get(),
                ZombieKitItems.LEATHER_UPPER_GUARD.get(), ZombieKitItems.MAGAZINE_LOWER_GUARD.get());
        assertProtection(test, player, 17, 12);
        assertBlockChance(test, player, 1.99f, 67);
        assertBlockChance(test, player, 3.5f, 30);
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void guardCancelsDirectMelee(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipGuards(player, ZombieKitItems.RIOT_VISOR.get(), ZombieKitItems.RIOT_SUIT_TORSO_GUARD.get(),
                ZombieKitItems.RIOT_ARM_GUARD.get(), ZombieKitItems.RIOT_LEG_GUARD.get());
        Player attacker = test.makeMockSurvivalPlayer();
        DamageSources sources = player.damageSources();
        DamageSource melee = sources.playerAttack(attacker);
        float health = player.getHealth();
        test.assertTrue(!player.hurt(melee, 3.99f) && player.getHealth() == health, "Weak melee hit was not blocked");
        test.assertTrue(attachmentWear(player) == 1, "Successful block must wear exactly one attachment by one point");
        test.assertTrue(player.getInventory().armor.stream().noneMatch(ItemStack::isDamaged), "Successful block wore the host");

        DamageSource customMelee = new DamageSource(Holder.direct(new DamageType("test_melee", 0.1f)), attacker);
        test.assertTrue(!player.hurt(customMelee, 3.99f) && player.getHealth() == health,
                "Untagged direct melee hit was not blocked");
        test.assertTrue(attachmentWear(player) == 2, "Untagged direct melee should wear one attachment");

        test.assertTrue(player.hurt(melee, 9), "Strong melee hit was blocked");
        int afterStrongHit = attachmentWear(player);
        test.assertTrue(!player.hurt(melee, 3), "Weak hit was not rejected by the hurt cooldown");
        test.assertTrue(attachmentWear(player) == afterStrongHit, "Cooldown-rejected hit wore the guard");

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        int chestWear = chest.getDamageValue();
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(sources.trident(attacker, attacker), 1), "Projectile was blocked");
        test.assertTrue(chest.getDamageValue() == chestWear + 1, "The chest should take its own projectile wear");
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(sources.thorns(attacker), 1), "Thorns was blocked");
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(sources.fall(), 1), "Fall was blocked");
        test.assertTrue(attachmentWear(player) == afterStrongHit, "Non-melee damage wore a melee guard");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void guardArmorWearUsesHostSlots(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipGuards(player, ZombieKitItems.NIGHT_OPTIC.get(), ZombieKitItems.RIOT_SUIT_TORSO_GUARD.get(),
                ZombieKitItems.RIOT_ARM_GUARD.get(), ZombieKitItems.RIOT_LEG_GUARD.get());
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
        DamageSource source = player.damageSources().playerAttack(test.makeMockSurvivalPlayer());
        test.assertTrue(player.hurt(source, 9), "Expected normal armor wear");
        test.assertTrue(head.getDamageValue() == 2, "Night optic should leave wear on the helmet");
        int vestDamage = ArmorLoadout.child(chest, ArmorSlot.VEST.slotId()).getDamageValue();
        int armDamage = ArmorLoadout.child(chest, ArmorSlot.ARMS.slotId()).getDamageValue();
        test.assertTrue(chest.getDamageValue() == 0 && vestDamage + armDamage == 2,
                "Only one of chest and arm guards should take the chest slot's wear");
        ItemStack legGuard = ArmorLoadout.child(legs, ArmorSlot.LEGS.slotId());
        test.assertTrue(legGuard.getDamageValue() == 2 && legs.getDamageValue() == 0 && feet.getDamageValue() == 0,
                "Tactical boots and leggings should share one guard wear deduction");
        test.assertTrue(legGuard.getMaxDamage() == 610, "Wrong lower guard maximum durability");

        legGuard.setDamageValue(legGuard.getMaxDamage() - 1);
        ArmorLoadout.write(legs, List.of(ArmorSlot.LEGS.slotId()), legGuard);
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(source, 9), "Expected the lower guard to break");
        test.assertTrue(ArmorLoadout.child(legs, ArmorSlot.LEGS.slotId()).isEmpty()
                && legs.getDamageValue() == 0 && feet.getDamageValue() == 0, "Breaking a guard redirected the same hit");

        ItemStack carrier = new ItemStack(ZombieKitItems.PLATE_CARRIER.get());
        test.assertTrue(!((ArmorAttachment) carrier.getItem()).absorbsArmorWear(carrier),
                "The empty carrier should not opt in to normal armor wear");
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        test.assertTrue(player.hurt(source, 9), "Expected host wear after guard removal");
        test.assertTrue(legs.getDamageValue() == 2 && feet.getDamageValue() == 2, "Hosts should take wear on the next hit");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void shieldBlocksBeforeGuards(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        equipGuards(player, ZombieKitItems.RIOT_VISOR.get(), ZombieKitItems.RIOT_SUIT_TORSO_GUARD.get(),
                ZombieKitItems.RIOT_ARM_GUARD.get(), ZombieKitItems.RIOT_LEG_GUARD.get());
        ItemStack shield = new ItemStack(Items.SHIELD);
        player.setItemInHand(InteractionHand.MAIN_HAND, shield);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        for (int tick = 0; tick < 6; tick++) player.tick();
        test.assertTrue(player.isBlocking(), "Expected an active shield");

        Player attacker = test.makeMockSurvivalPlayer();
        Vec3 position = player.position().add(player.getViewVector(1).scale(2));
        attacker.setPos(position.x, position.y, position.z);
        player.hurt(player.damageSources().playerAttack(attacker), 3.5f);
        test.assertTrue(shield.getDamageValue() > 0, "Expected shield to absorb the hit");
        test.assertTrue(attachmentWear(player) == 0 && player.getInventory().armor.stream().noneMatch(ItemStack::isDamaged),
                "A shield block should leave armor and guards intact");
        test.succeed();
    }

    private static int attachmentWear(Player player) {
        return ArmorLoadout.slots(player).stream().mapToInt(entry -> entry.stack().getDamageValue()).sum();
    }

    @GameTest(template = "shelter/touring_car")
    public static void guardTooltipsUseEffectValues(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        ItemStack riotArms = new ItemStack(ZombieKitItems.RIOT_ARM_GUARD.get());
        ItemStack magazineArms = new ItemStack(ZombieKitItems.MAGAZINE_UPPER_GUARD.get());

        assertTooltipLine(test, riotArms.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                "attribute.modifier.plus.0", "4", Component.translatable(Attributes.ARMOR.getDescriptionId()));
        assertTooltipLine(test, magazineArms.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                "attribute.modifier.plus.0", "1", Component.translatable(Attributes.ARMOR_TOUGHNESS.getDescriptionId()));
        assertTooltipLine(test, riotArms.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                "armor.zombiekit.tooltip.melee_block_range", "4", "8", 7);
        test.assertTrue(magazineArms.getTooltipLines(player, TooltipFlag.Default.NORMAL).stream().noneMatch(line ->
                line.getContents() instanceof TranslatableContents contents
                        && contents.getKey().equals("armor.zombiekit.tooltip.melee_block_range")),
                "Magazine guard should omit the zero-chance melee range");

        ForgeConfigSpec.IntValue chance = ArmorAttachmentConfig.RIOT_ARMS.lightBlockPercent();
        int original = chance.get();
        try {
            chance.set(24);
            assertTooltipLine(test, riotArms.getTooltipLines(player, TooltipFlag.Default.NORMAL),
                    "armor.zombiekit.tooltip.melee_block_below", "4", 24);
        } finally {
            chance.set(original);
        }
        test.succeed();
    }

    private static void assertTooltipLine(GameTestHelper test, List<Component> lines, String key, Object... args) {
        test.assertTrue(lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals(key) && Arrays.equals(contents.getArgs(), args)),
                "Expected tooltip line " + key + " with " + Arrays.toString(args));
    }

    private static void equipGuards(Player player, Item face, Item torso, Item arms, Item legs) {
        ItemStack head = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_HELMET.get());
        ItemStack faceStack = new ItemStack(face);
        ArmorSlot faceSlot = ArmorSlot.MASK.accepts().test(faceStack) ? ArmorSlot.MASK : ArmorSlot.FRONT;
        ArmorLoadout.write(head, List.of(faceSlot.slotId()), faceStack);
        player.setItemSlot(EquipmentSlot.HEAD, head);
        ItemStack chest = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
        ArmorLoadout.write(chest, List.of(ArmorSlot.VEST.slotId()), new ItemStack(torso));
        ArmorLoadout.write(chest, List.of(ArmorSlot.ARMS.slotId()), new ItemStack(arms));
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        ItemStack leggings = new ItemStack(ZombieKitItems.STANDARD_TACTICAL_LEGGINGS.get());
        ArmorLoadout.write(leggings, List.of(ArmorSlot.LEGS.slotId()), new ItemStack(legs));
        player.setItemSlot(EquipmentSlot.LEGS, leggings);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ZombieKitItems.STANDARD_TACTICAL_BOOTS.get()));
    }

    private static void assertProtection(GameTestHelper test, Player player, double armor, double toughness) {
        test.assertTrue(attributeTotal(player, Attributes.ARMOR) == armor, "Wrong armor total, expected " + armor);
        test.assertTrue(attributeTotal(player, Attributes.ARMOR_TOUGHNESS) == toughness, "Wrong toughness total, expected " + toughness);
    }

    private static double attributeTotal(Player player, Attribute attribute) {
        double total = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            total += player.getItemBySlot(slot).getAttributeModifiers(slot).get(attribute).stream()
                    .mapToDouble(AttributeModifier::getAmount).sum();
        }
        return total;
    }

    private static void assertBlockChance(GameTestHelper test, Player player, float damage, int expected) {
        DamageSource source = player.damageSources().playerAttack(player);
        int total = 0;
        for (ArmorLoadout.Entry entry : ArmorLoadout.slots(player)) {
            if (!(entry.stack().getItem() instanceof ArmorAttachment part)) continue;
            for (ArmorEffect effect : part.getEffects(entry.stack())) {
                if (effect instanceof ArmorEffect.Damage hit && hit.matches(player, source, entry.stack(), damage)) {
                    total += hit.blockWeight(entry.stack(), damage);
                }
            }
        }
        int actual = Math.min(100, total);
        test.assertTrue(actual == expected, "Expected " + expected + "% at " + damage + " damage, got " + actual + "%");
    }

    @GameTest(template="shelter/touring_car")
    public static void sportsFaceguardUsesMaskSlot(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        ItemStack helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
        ArmorLoadout.Path front = new ArmorLoadout.Path(EquipmentSlot.HEAD, List.of(ArmorSlot.FRONT.slotId()));
        ArmorLoadout.Path mask = new ArmorLoadout.Path(EquipmentSlot.HEAD, List.of(ArmorSlot.MASK.slotId()));
        ItemStack faceguard = ZombieKitItems.SPORTS_FACEGUARD.get().getDefaultInstance();
        ItemStack optic = ZombieKitItems.NIGHT_OPTIC.get().getDefaultInstance();
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.getInventory().setItem(0, faceguard);
        player.getInventory().setItem(1, optic);
        test.assertTrue(!ArmorLoadout.exchange(player, front, 0, true), "Faceguard still fits the front slot");
        test.assertTrue(ArmorLoadout.exchange(player, mask, 0, true), "Faceguard does not fit the mask slot");
        test.assertTrue(ArmorLoadout.exchange(player, front, 1, true), "Faceguard blocks the front mount");

        test.succeed();
    }

    @GameTest(template="shelter/touring_car")
    public static void locksAndFullInventory(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        Inventory bag = player.getInventory();
        player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(ZombieKitItems.STANDARD_TACTICAL_HELMET.get()));
        ArmorLoadout.Path mask = new ArmorLoadout.Path(EquipmentSlot.HEAD,List.of(ArmorSlot.MASK.slotId()));
        ArmorLoadout.Path visor = new ArmorLoadout.Path(EquipmentSlot.HEAD,List.of(ArmorSlot.FRONT.slotId()));
        test.assertTrue(ArmorLoadout.slots(player).size()==3,"Expected front, mask and side mounts");
        bag.setItem(0,new ItemStack(ZombieKitItems.HALF_RESPIRATOR.get()));
        bag.setItem(1,new ItemStack(ZombieKitItems.RIOT_VISOR.get()));
        test.assertTrue(ArmorLoadout.exchange(player,mask,0,true),"Mask install failed");
        test.assertTrue(!ArmorLoadout.exchange(player,visor,1,true),"New lock over occupied slot");
        test.assertTrue(ArmorLoadout.exchange(player,mask,-1,true),"Mask removal failed");
        test.assertTrue(ArmorLoadout.exchange(player,visor,1,true),"Visor install failed");
        test.assertTrue(!ArmorLoadout.exchange(player,mask,0,true),"Active mask lock ignored");
        bag.setItem(1,new ItemStack(ZombieKitItems.NIGHT_OPTIC.get()));
        test.assertTrue(ArmorLoadout.exchange(player,visor,1,true),"Optic did not replace visor");
        test.assertTrue(bag.getItem(1).is(ZombieKitItems.RIOT_VISOR.get()),"Visor was not returned");
        test.assertTrue(ArmorLoadout.exchange(player,mask,0,true),"Replacing visor did not unlock mask");
        player.setItemSlot(EquipmentSlot.CHEST,new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get()));
        ArmorLoadout.Path vest = new ArmorLoadout.Path(EquipmentSlot.CHEST,List.of(ArmorSlot.VEST.slotId()));
        ArmorLoadout.Path plate = new ArmorLoadout.Path(EquipmentSlot.CHEST,List.of(ArmorSlot.VEST.slotId(),ArmorSlot.PLATE.slotId()));
        bag.setItem(1,new ItemStack(ZombieKitItems.PLATE_CARRIER.get()));
        test.assertTrue(ArmorLoadout.exchange(player,vest,1,true),"Carrier install failed");
        ItemStack steel = new ItemStack(ZombieKitItems.SPECIAL_STEEL_PLATE.get());
        steel.setDamageValue(9);
        bag.setItem(1,steel);
        test.assertTrue(ArmorLoadout.exchange(player,plate,1,true),"Steel install failed");
        for (int i=0;i<bag.items.size();i++) bag.setItem(i,new ItemStack(Items.STONE,64));
        test.assertTrue(!ArmorLoadout.exchange(player,plate,-1,true),"Full inventory removal accepted");
        bag.setItem(5,new ItemStack(ZombieKitItems.CERAMIC_COMPOSITE_PLATE.get()));
        test.assertTrue(ArmorLoadout.exchange(player,plate,5,true),"Full inventory swap rejected");
        test.assertTrue(bag.getItem(5).is(ZombieKitItems.SPECIAL_STEEL_PLATE.get()) && bag.getItem(5).getDamageValue()==9,"Steel stack was lost");
        bag.setItem(4,ItemStack.EMPTY);
        test.assertTrue(ArmorLoadout.exchange(player,vest,-1,true),"Carrier removal failed");
        test.assertTrue(ArmorLoadout.child(bag.getItem(4),ArmorSlot.PLATE.slotId()).is(ZombieKitItems.CERAMIC_COMPOSITE_PLATE.get()),"Nested plate was lost");
        test.succeed();
    }

}
