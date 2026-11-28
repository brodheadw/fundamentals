package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import com.mojang.serialization.Codec;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Instruments for what happens out of sight: the Geiger counter, the seismometer and the radio telescope; and for the weather
 * and the land: the hair hygrometer, the weather radar, the weather balloon, the aerial camera and the magnetometer; and from orbit, the
 * Earth-observation satellite and the ground station that tasks it; and on the bench, the arc spectrometer that assays a sample and
 * the oscilloscope that traces a signal; and for a mountain laboratory, the dip needle, the gravimeter and the transit telescope;
 * and under the ground, the ground-penetrating radar, the muon telescope, the seismograph and its geophones, and the holotable
 * that shows what they found.
 */
public final class Survey {

    private static final String[] POINTS = {"N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};

    private static Block muonTelescope, geophone, seismograph, holotable, strikePlate;
    private static BlockEntityType<MuonTelescopeBlockEntity> muonTelescopeEntity;
    private static BlockEntityType<SeismographBlockEntity> seismographEntity;
    private static BlockEntityType<HolotableBlockEntity> holotableEntity;
    private static final DataComponentType<Integer> RADAR_BAND = DataComponentType.<Integer>builder()
            .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    private static Item groundRadar, muonTelescopeItem, geophoneItem, seismographItem, holotableItem, surveyRecord, scintillator, photomultiplier, strikePlateItem;
    private static Block seismometer, radioTelescope, hygrometer, weatherRadar, groundStation, spectrometer, oscilloscope, dipNeedle, gravimeter, transitTelescope;
    private static BlockEntityType<SpectrometerBlockEntity> spectrometerEntity;
    private static BlockEntityType<OscilloscopeBlockEntity> oscilloscopeEntity;
    private static BlockEntityType<DipNeedleBlockEntity> dipNeedleEntity;
    private static BlockEntityType<GravimeterBlockEntity> gravimeterEntity;
    private static BlockEntityType<TransitTelescopeBlockEntity> transitTelescopeEntity;
    private static BlockEntityType<SeismometerBlockEntity> seismometerEntity;
    private static BlockEntityType<RadioTelescopeBlockEntity> radioTelescopeEntity;
    private static BlockEntityType<HygrometerBlockEntity> hygrometerEntity;
    private static BlockEntityType<WeatherRadarBlockEntity> weatherRadarEntity;
    private static BlockEntityType<GroundStationBlockEntity> groundStationEntity;
    private static EntityType<WeatherBalloon> weatherBalloonEntity;
    private static Item geigerCounter, seismometerItem, radioTelescopeItem, hygrometerItem, weatherRadarItem, weatherBalloon, aerialCamera, magnetometer,
            satellite, groundStationItem, spectrometerItem, oscilloscopeItem, assaySlip, dipNeedleItem, gravimeterItem, transitTelescopeItem;

    private Survey() {}

    public static Block muonTelescope() { return muonTelescope; }
    public static Block geophone() { return geophone; }
    public static Block seismograph() { return seismograph; }
    public static Block holotable() { return holotable; }
    public static BlockEntityType<MuonTelescopeBlockEntity> muonTelescopeEntity() { return muonTelescopeEntity; }
    public static BlockEntityType<SeismographBlockEntity> seismographEntity() { return seismographEntity; }
    public static BlockEntityType<HolotableBlockEntity> holotableEntity() { return holotableEntity; }
    public static DataComponentType<Integer> radarBand() { return RADAR_BAND; }
    public static Item groundRadar() { return groundRadar; }
    public static Item surveyRecord() { return surveyRecord; }
    public static Block seismometer() { return seismometer; }
    public static Block radioTelescope() { return radioTelescope; }
    public static Block hygrometer() { return hygrometer; }
    public static Block weatherRadar() { return weatherRadar; }
    public static Block groundStation() { return groundStation; }
    public static Block spectrometer() { return spectrometer; }
    public static Block oscilloscope() { return oscilloscope; }
    public static BlockEntityType<SpectrometerBlockEntity> spectrometerEntity() { return spectrometerEntity; }
    public static BlockEntityType<OscilloscopeBlockEntity> oscilloscopeEntity() { return oscilloscopeEntity; }
    public static Item assaySlip() { return assaySlip; }
    public static Block dipNeedle() { return dipNeedle; }
    public static Block gravimeter() { return gravimeter; }
    public static Block transitTelescope() { return transitTelescope; }
    public static BlockEntityType<DipNeedleBlockEntity> dipNeedleEntity() { return dipNeedleEntity; }
    public static BlockEntityType<GravimeterBlockEntity> gravimeterEntity() { return gravimeterEntity; }
    public static BlockEntityType<TransitTelescopeBlockEntity> transitTelescopeEntity() { return transitTelescopeEntity; }
    public static BlockEntityType<SeismometerBlockEntity> seismometerEntity() { return seismometerEntity; }
    public static BlockEntityType<RadioTelescopeBlockEntity> radioTelescopeEntity() { return radioTelescopeEntity; }
    public static BlockEntityType<HygrometerBlockEntity> hygrometerEntity() { return hygrometerEntity; }
    public static BlockEntityType<WeatherRadarBlockEntity> weatherRadarEntity() { return weatherRadarEntity; }
    public static BlockEntityType<GroundStationBlockEntity> groundStationEntity() { return groundStationEntity; }
    public static EntityType<WeatherBalloon> weatherBalloonEntity() { return weatherBalloonEntity; }
    public static Item weatherBalloon() { return weatherBalloon; }
    public static Item satellite() { return satellite; }
    public static List<Item> items() {
        return List.of(geigerCounter, seismometerItem, radioTelescopeItem, hygrometerItem, weatherRadarItem, weatherBalloon, aerialCamera, magnetometer,
                satellite, groundStationItem, spectrometerItem, oscilloscopeItem, dipNeedleItem, gravimeterItem, transitTelescopeItem,
                groundRadar, scintillator, photomultiplier, muonTelescopeItem, geophoneItem, seismographItem, holotableItem, strikePlateItem);
    }

    /** The compass point, of sixteen, from one place toward another: north is toward negative z. */
    public static String bearing(double dx, double dz) {
        double degrees = Math.toDegrees(Math.atan2(dx, -dz));
        return POINTS[(int) Math.floorMod(Math.round(degrees / 22.5), 16)];
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        seismometer = new SurveyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.COPPER).noOcclusion(),
                Survey::seismometerEntity, SeismometerBlockEntity::new, true);
        radioTelescope = new SurveyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion(),
                Survey::radioTelescopeEntity, RadioTelescopeBlockEntity::new, false);
        hygrometer = new SurveyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.COPPER).noOcclusion(),
                Survey::hygrometerEntity, HygrometerBlockEntity::new, true);
        weatherRadar = new SurveyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion(),
                Survey::weatherRadarEntity, WeatherRadarBlockEntity::new, false);
        registry.accept(Fundamentals.id("seismometer"), seismometer);
        registry.accept(Fundamentals.id("radio_telescope"), radioTelescope);
        registry.accept(Fundamentals.id("hygrometer"), hygrometer);
        registry.accept(Fundamentals.id("weather_radar"), weatherRadar);
        groundStation = new GroundStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion());
        registry.accept(Fundamentals.id("ground_station"), groundStation);
        spectrometer = new SpectrometerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion());
        oscilloscope = new OscilloscopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.METAL).noOcclusion());
        registry.accept(Fundamentals.id("spectrometer"), spectrometer);
        registry.accept(Fundamentals.id("oscilloscope"), oscilloscope);
        dipNeedle = new BenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.COPPER).noOcclusion(),
                Survey::dipNeedleEntity, DipNeedleBlockEntity::new, Block.box(2, 0, 2, 14, 4, 14));
        gravimeter = new BenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.METAL).noOcclusion(),
                Survey::gravimeterEntity, GravimeterBlockEntity::new, Block.box(2, 0, 2, 14, 12, 14));
        transitTelescope = new BenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion(),
                Survey::transitTelescopeEntity, TransitTelescopeBlockEntity::new, Block.box(3, 0, 3, 13, 16, 13));
        registry.accept(Fundamentals.id("dip_needle"), dipNeedle);
        registry.accept(Fundamentals.id("gravimeter"), gravimeter);
        registry.accept(Fundamentals.id("transit_telescope"), transitTelescope);
        muonTelescope = new MuonTelescopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion());
        geophone = new GeophoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.5F).sound(SoundType.METAL).noOcclusion());
        seismograph = new SeismographBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.5F).sound(SoundType.METAL).noOcclusion());
        holotable = new HolotableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F).sound(SoundType.METAL).noOcclusion()
                .lightLevel(state -> 6));
        registry.accept(Fundamentals.id("muon_telescope"), muonTelescope);
        registry.accept(Fundamentals.id("geophone"), geophone);
        registry.accept(Fundamentals.id("seismograph"), seismograph);
        registry.accept(Fundamentals.id("holotable"), holotable);
        strikePlate = new StrikePlateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.ANVIL).noOcclusion());
        registry.accept(Fundamentals.id("strike_plate"), strikePlate);
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        seismometerEntity = BlockEntityType.Builder.of(SeismometerBlockEntity::new, seismometer).build(null);
        radioTelescopeEntity = BlockEntityType.Builder.of(RadioTelescopeBlockEntity::new, radioTelescope).build(null);
        hygrometerEntity = BlockEntityType.Builder.of(HygrometerBlockEntity::new, hygrometer).build(null);
        weatherRadarEntity = BlockEntityType.Builder.of(WeatherRadarBlockEntity::new, weatherRadar).build(null);
        registry.accept(Fundamentals.id("seismometer"), seismometerEntity);
        registry.accept(Fundamentals.id("radio_telescope"), radioTelescopeEntity);
        registry.accept(Fundamentals.id("hygrometer"), hygrometerEntity);
        registry.accept(Fundamentals.id("weather_radar"), weatherRadarEntity);
        groundStationEntity = BlockEntityType.Builder.of(GroundStationBlockEntity::new, groundStation).build(null);
        registry.accept(Fundamentals.id("ground_station"), groundStationEntity);
        spectrometerEntity = BlockEntityType.Builder.of(SpectrometerBlockEntity::new, spectrometer).build(null);
        oscilloscopeEntity = BlockEntityType.Builder.of(OscilloscopeBlockEntity::new, oscilloscope).build(null);
        registry.accept(Fundamentals.id("spectrometer"), spectrometerEntity);
        registry.accept(Fundamentals.id("oscilloscope"), oscilloscopeEntity);
        dipNeedleEntity = BlockEntityType.Builder.of(DipNeedleBlockEntity::new, dipNeedle).build(null);
        gravimeterEntity = BlockEntityType.Builder.of(GravimeterBlockEntity::new, gravimeter).build(null);
        transitTelescopeEntity = BlockEntityType.Builder.of(TransitTelescopeBlockEntity::new, transitTelescope).build(null);
        registry.accept(Fundamentals.id("dip_needle"), dipNeedleEntity);
        registry.accept(Fundamentals.id("gravimeter"), gravimeterEntity);
        registry.accept(Fundamentals.id("transit_telescope"), transitTelescopeEntity);
        muonTelescopeEntity = BlockEntityType.Builder.of(MuonTelescopeBlockEntity::new, muonTelescope).build(null);
        seismographEntity = BlockEntityType.Builder.of(SeismographBlockEntity::new, seismograph).build(null);
        holotableEntity = BlockEntityType.Builder.of(HolotableBlockEntity::new, holotable).build(null);
        registry.accept(Fundamentals.id("muon_telescope"), muonTelescopeEntity);
        registry.accept(Fundamentals.id("seismograph"), seismographEntity);
        registry.accept(Fundamentals.id("holotable"), holotableEntity);
    }

    public static void registerComponents(BiConsumer<ResourceLocation, DataComponentType<?>> registry) {
        registry.accept(Fundamentals.id("survey_record"), SurveyRecord.COMPONENT);
        registry.accept(Fundamentals.id("radar_band"), RADAR_BAND);
    }

    /** A block's item with a line under its name saying what it is. */
    private static BlockItem described(Block block, String name) {
        return new BlockItem(block, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable("tooltip.fundamentals." + name).withStyle(ChatFormatting.GRAY));
            }
        };
    }

    public static void registerEntities(BiConsumer<ResourceLocation, EntityType<?>> registry) {
        weatherBalloonEntity = EntityType.Builder.<WeatherBalloon>of(WeatherBalloon::new, MobCategory.MISC).sized(0.8F, 1.2F)
                .clientTrackingRange(16).updateInterval(5).build(Fundamentals.id("weather_balloon").toString());
        registry.accept(Fundamentals.id("weather_balloon"), weatherBalloonEntity);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        registry.accept(Fundamentals.id("geiger_counter"), geigerCounter = new GeigerCounterItem(new Item.Properties().stacksTo(1)));
        registry.accept(Fundamentals.id("seismometer"), seismometerItem = new BlockItem(seismometer, new Item.Properties()));
        registry.accept(Fundamentals.id("radio_telescope"), radioTelescopeItem = new BlockItem(radioTelescope, new Item.Properties()));
        registry.accept(Fundamentals.id("hygrometer"), hygrometerItem = new BlockItem(hygrometer, new Item.Properties()));
        registry.accept(Fundamentals.id("weather_radar"), weatherRadarItem = new BlockItem(weatherRadar, new Item.Properties()));
        registry.accept(Fundamentals.id("weather_balloon"), weatherBalloon = new WeatherBalloonItem(new Item.Properties().stacksTo(16)));
        registry.accept(Fundamentals.id("aerial_camera"), aerialCamera = new AerialCameraItem(new Item.Properties().stacksTo(1)));
        registry.accept(Fundamentals.id("magnetometer"), magnetometer = new MagnetometerItem(new Item.Properties().stacksTo(1)));
        registry.accept(Fundamentals.id("satellite"), satellite = new SatelliteItem(new Item.Properties().stacksTo(1)));
        registry.accept(Fundamentals.id("ground_station"), groundStationItem = new BlockItem(groundStation, new Item.Properties()));
        registry.accept(Fundamentals.id("spectrometer"), spectrometerItem = new BlockItem(spectrometer, new Item.Properties()));
        registry.accept(Fundamentals.id("oscilloscope"), oscilloscopeItem = new BlockItem(oscilloscope, new Item.Properties()));
        registry.accept(Fundamentals.id("assay_slip"), assaySlip = new Item(new Item.Properties().stacksTo(1)));
        registry.accept(Fundamentals.id("dip_needle"), dipNeedleItem = new BlockItem(dipNeedle, new Item.Properties()));
        registry.accept(Fundamentals.id("gravimeter"), gravimeterItem = new BlockItem(gravimeter, new Item.Properties()));
        registry.accept(Fundamentals.id("transit_telescope"), transitTelescopeItem = new BlockItem(transitTelescope, new Item.Properties()));
        registry.accept(Fundamentals.id("ground_radar"), groundRadar = new GroundRadarItem(new Item.Properties().stacksTo(1)));
        registry.accept(Fundamentals.id("plastic_scintillator"), scintillator = new Item(new Item.Properties()));
        registry.accept(Fundamentals.id("photomultiplier_tube"), photomultiplier = new Item(new Item.Properties()));
        registry.accept(Fundamentals.id("muon_telescope"), muonTelescopeItem = described(muonTelescope, "muon_telescope"));
        registry.accept(Fundamentals.id("geophone"), geophoneItem = described(geophone, "geophone"));
        registry.accept(Fundamentals.id("strike_plate"), strikePlateItem = described(strikePlate, "strike_plate"));
        registry.accept(Fundamentals.id("seismograph"), seismographItem = described(seismograph, "seismograph"));
        registry.accept(Fundamentals.id("holotable"), holotableItem = described(holotable, "holotable"));
        registry.accept(Fundamentals.id("survey_record"), surveyRecord = new SurveyRecordItem(new Item.Properties().stacksTo(1)));
    }
}
