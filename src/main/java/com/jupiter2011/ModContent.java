package com.jupiter2011;

import com.jupiter2011.block.TaskBlock;
import com.jupiter2011.entity.CrewMemberEntity;
import com.jupiter2011.entity.GubbyEntity;
import com.jupiter2011.entity.KeyEntity;
import com.jupiter2011.item.SpaceGunItem;
import com.jupiter2011.worldgen.RocketFeature;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.jupiter2011.Jupiter2011Mod.id;

public final class ModContent {
    public static final RegistryKey<World> SPACE = RegistryKey.of(RegistryKeys.WORLD, id("space"));

    public static EntityType<CrewMemberEntity> CREW;
    public static EntityType<KeyEntity> KEY;
    public static EntityType<GubbyEntity> GUBBY;

    public static Item SPACE_GUN, SPACE_RATION, WRENCH, PLUNGER, GUBBY_SNACK, GUBBY_DRINK, SAFE_KEY;
    public static Item SPACE_HELMET, SPACE_CHESTPLATE, SPACE_LEGGINGS, SPACE_BOOTS;
    public static Block BROKEN_TOILET, TOOL_CRATE, SNACK_CRATE, DRINK_DISPENSER, LOCKER, ESCAPE_HATCH;
    public static RegistryEntry<ArmorMaterial> SUIT_MATERIAL;
    public static Feature<DefaultFeatureConfig> ROCKET_FEATURE;
    public static SoundEvent INCIDENT_A, INCIDENT_FULL;
    public static ItemGroup GROUP;

    private static Item item(String name, Item item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    private static Block block(String name, TaskBlock.Kind kind) {
        Block b = Registry.register(Registries.BLOCK, id(name), new TaskBlock(
                AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY)
                        .strength(-1.0f, 3600000.0f).sounds(BlockSoundGroup.METAL)
                        .pistonBehavior(PistonBehavior.BLOCK), kind));
        Registry.register(Registries.ITEM, id(name), new BlockItem(b, new Item.Settings()));
        return b;
    }


    public static void init() {
        CREW = Registry.register(Registries.ENTITY_TYPE, id("crew_member"),
                EntityType.Builder.create(CrewMemberEntity::new, SpawnGroup.MISC)
                        .dimensions(0.6f, 1.8f).maxTrackingRange(10).build("crew_member"));
        KEY = Registry.register(Registries.ENTITY_TYPE, id("key"),
                EntityType.Builder.create(KeyEntity::new, SpawnGroup.MISC)
                        .dimensions(0.7f, 1.6f).maxTrackingRange(10).build("key"));
        GUBBY = Registry.register(Registries.ENTITY_TYPE, id("gubby"),
                EntityType.Builder.create(GubbyEntity::new, SpawnGroup.MISC)
                        .dimensions(0.7f, 0.6f).maxTrackingRange(8).build("gubby"));
        FabricDefaultAttributeRegistry.register(CREW, CrewMemberEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(KEY, KeyEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(GUBBY, GubbyEntity.createAttributes());

        SPACE_GUN = item("space_gun", new SpaceGunItem(new Item.Settings().maxCount(1)));
        SPACE_RATION = item("space_ration", new Item(new Item.Settings().food(
                new FoodComponent.Builder().nutrition(10).saturationModifier(0.9f).alwaysEdible().build())));
        WRENCH = item("wrench", new Item(new Item.Settings().maxCount(1)));
        PLUNGER = item("plunger", new Item(new Item.Settings().maxCount(1)));
        GUBBY_SNACK = item("gubby_snack", new Item(new Item.Settings().maxCount(1)));
        GUBBY_DRINK = item("gubby_drink", new Item(new Item.Settings().maxCount(1)));
        SAFE_KEY = item("safe_key", new Item(new Item.Settings().maxCount(1)));

        Map<ArmorItem.Type, Integer> def = new EnumMap<>(ArmorItem.Type.class);
        def.put(ArmorItem.Type.BOOTS, 1);
        def.put(ArmorItem.Type.LEGGINGS, 2);
        def.put(ArmorItem.Type.CHESTPLATE, 3);
        def.put(ArmorItem.Type.HELMET, 1);
        def.put(ArmorItem.Type.BODY, 3);
        SUIT_MATERIAL = Registry.registerReference(Registries.ARMOR_MATERIAL, id("space_suit"),
                new ArmorMaterial(def, 5, SoundEvents.ITEM_ARMOR_EQUIP_IRON, () -> Ingredient.EMPTY,
                        List.of(new ArmorMaterial.Layer(id("space_suit"))), 0.0f, 0.0f));
        SPACE_HELMET = item("space_helmet", new ArmorItem(SUIT_MATERIAL, ArmorItem.Type.HELMET, new Item.Settings().maxCount(1)));
        SPACE_CHESTPLATE = item("space_chestplate", new ArmorItem(SUIT_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Settings().maxCount(1)));
        SPACE_LEGGINGS = item("space_leggings", new ArmorItem(SUIT_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Settings().maxCount(1)));
        SPACE_BOOTS = item("space_boots", new ArmorItem(SUIT_MATERIAL, ArmorItem.Type.BOOTS, new Item.Settings().maxCount(1)));

        BROKEN_TOILET = block("broken_toilet", TaskBlock.Kind.TOILET);
        TOOL_CRATE = block("tool_crate", TaskBlock.Kind.TOOL_CRATE);
        SNACK_CRATE = block("snack_crate", TaskBlock.Kind.SNACK_CRATE);
        DRINK_DISPENSER = block("drink_dispenser", TaskBlock.Kind.DRINK);
        LOCKER = block("locker", TaskBlock.Kind.LOCKER);
        ESCAPE_HATCH = block("escape_hatch", TaskBlock.Kind.HATCH);

        INCIDENT_A = Registry.register(Registries.SOUND_EVENT, id("incident_a"), SoundEvent.of(id("incident_a")));
        INCIDENT_FULL = Registry.register(Registries.SOUND_EVENT, id("incident_full"), SoundEvent.of(id("incident_full")));

        ROCKET_FEATURE = Registry.register(Registries.FEATURE, id("rocket"), new RocketFeature(DefaultFeatureConfig.CODEC));

        GROUP = Registry.register(Registries.ITEM_GROUP, id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(SPACE_GUN))
                .displayName(Text.literal("Jupiter 2011"))
                .entries((ctx, e) -> {
                    e.add(SPACE_GUN); e.add(SPACE_RATION); e.add(WRENCH); e.add(PLUNGER);
                    e.add(GUBBY_SNACK); e.add(GUBBY_DRINK); e.add(SAFE_KEY);
                    e.add(SPACE_HELMET); e.add(SPACE_CHESTPLATE); e.add(SPACE_LEGGINGS); e.add(SPACE_BOOTS);
                    e.add(BROKEN_TOILET); e.add(TOOL_CRATE); e.add(SNACK_CRATE);
                    e.add(DRINK_DISPENSER); e.add(LOCKER); e.add(ESCAPE_HATCH);
                }).build());
    }
}
