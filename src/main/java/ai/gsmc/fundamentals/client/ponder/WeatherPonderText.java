package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/weather.py.
public final class WeatherPonderText {

    public static final String HEADER = "Reading the weather";
    public static final String[] TEXTS = {
            "A barometer reads the air pressure where it stands. The mercury barometer is a wheel dial, fixed to any face of a block. The Fortin barometer is a mercury column: hang it on a wall or stand it on the floor.",
            "Each keeps an hour of its own readings, so its trend is measured, not told. The glass falls over the quarter day before rain: a steep fall is rain on its way, a rise is clearing. Use it with an empty hand, or look with goggles, for the pressure in hPa and mmHg and the trend.",
            "Pressure falls with height too, so a barometer reads lower on a mountain. The goggles give the altitude its reading stands for.",
            "A comparator beside a mercury or Fortin barometer gives the pressure: nothing at 940 hPa, fifteen at 1,060 hPa.",
            "The barograph records the glass. Its comparator gives the fall, not the pressure: nothing while it is steady or rising, full strength at a fall of 4 hPa an hour. Wire it to a lamp or a bell for a storm warning.",
            "The hair hygrometer reads relative humidity. It follows the biome's climate and the temperature, reads damper within two blocks of open water, and near saturation in rain. Goggles give the dew point; a comparator gives fifteen at saturation.",
            "While it rains, the weather radar sweeps sixteen bearings out to 256 blocks. It reports the nearest rain, snow or thunderstorm, which way and how far, how many bearings carry it, and the nearest ground where nothing falls. A comparator gives fifteen for weather overhead, less the farther off it is.",
            "The field mill reads the air's electric field: about 130 V/m on a fair day, tens of kilovolts in a storm. Its comparator runs on a log scale from fair weather to 50 kV/m.",
    };

    private WeatherPonderText() {}
}
