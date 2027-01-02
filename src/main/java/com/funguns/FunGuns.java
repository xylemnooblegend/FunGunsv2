package com.funguns;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("funguns")
public class FunGuns {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "funguns");

    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "funguns");
    public static final RegistryObject<Item> SCAR = gun("scar_l", GunType.SCAR);
    public static final RegistryObject<Item> AK = gun("ak47", GunType.AK);
    public static final RegistryObject<Item> FLAME = gun("flamethrower", GunType.FLAME);
    public static final RegistryObject<Item> FREEZE = gun("freeze_ray", GunType.FREEZE);

    public static final RegistryObject<Item> SLINGSHOT =
            ITEMS.register("slingshot", () -> new SlingshotItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RED_BALL =
            ITEMS.register("red_ball", () -> new Item(new Item.Properties()));

    public static final RegistryObject<EntityType<RedBall>> RED_BALL_ENTITY = ENTITIES.register("red_ball",
            () -> EntityType.Builder.<RedBall>of(RedBall::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("red_ball"));

    public static final RegistryObject<Item> BLASTER = gun("blaster", GunType.BLASTER);
    public static final RegistryObject<Item> STORMFORGE =
            ITEMS.register("stormforge", () -> new StormforgeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LIGHTNING_ORB =
            ITEMS.register("lightning_orb", () -> new Item(new Item.Properties()));
    public static final RegistryObject<EntityType<LightningBall>> LIGHTNING_BALL = ENTITIES.register("lightning_ball",
            () -> EntityType.Builder.<LightningBall>of(LightningBall::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(5).build("lightning_ball"));

    public static final RegistryObject<EntityType<LaserBeam>> LASER_BEAM = ENTITIES.register("laser_beam",
            () -> EntityType.Builder.<LaserBeam>of(LaserBeam::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(20).noSave().build("laser_beam"));

    public static final RegistryObject<Item> EXOGUN = gun("exogun", GunType.EXOGUN);
    public static final RegistryObject<Item> EXO_ORB =
            ITEMS.register("exo_orb", () -> new Item(new Item.Properties()));
    public static final RegistryObject<EntityType<ExoBolt>> EXO_BOLT = ENTITIES.register("exo_bolt",
            () -> EntityType.Builder.<ExoBolt>of(ExoBolt::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(5).build("exo_bolt"));

    public static final RegistryObject<EntityType<ExoBurst>> EXO_BURST = ENTITIES.register("exo_burst",
            () -> EntityType.Builder.<ExoBurst>of(ExoBurst::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(20).noSave().build("exo_burst"));

    public static final RegistryObject<Item> SCAR_MAG = ITEMS.register("scar_mag", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> AK_MAG = ITEMS.register("ak_mag", () -> new Item(new Item.Properties()));

    private static RegistryObject<Item> gun(String name, GunType type) {
        return ITEMS.register(name, () -> new GunItem(type, new Item.Properties().stacksTo(1)));
    }

    public FunGuns() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(this::addToTab);
    }

    private void addToTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(SCAR);
            event.accept(AK);
            event.accept(FLAME);
            event.accept(FREEZE);
            event.accept(SLINGSHOT);
            event.accept(BLASTER);
            event.accept(STORMFORGE);
            event.accept(EXOGUN);
        }
    }
}
