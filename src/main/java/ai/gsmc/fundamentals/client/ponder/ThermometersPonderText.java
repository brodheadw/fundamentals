package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/thermometers.py.
public final class ThermometersPonderText {

    public static final String HEADER = "Reading a temperature";
    public static final String[] TEXTS = {
            "A thermometer reads the temperature of the block it is fixed to. Place it against any face of that block: a wall, the floor or the ceiling.",
            "Each kind reads its own range. The spirit thermometer reads -60 to 150 \u00b0C, the mercury thermometer -39 to 357 \u00b0C and the bimetallic dial -50 to 500 \u00b0C. For furnace heat, the Type K thermocouple reads -200 to 1,260 \u00b0C and the Type S -50 to 1,600 \u00b0C.",
            "Glass thermometers burst past the top of their scale. A spirit thermometer sprays its red spirit; a mercury thermometer breaks, spills its mercury and leaves mercury vapour in the air. The dial and the thermocouples only run off the scale.",
            "A comparator reads it as a signal: nothing at the bottom of its range, fifteen at the top.",
            "Goggles give the reading in \u00b0C and \u00b0F and the range the thermometer reads, or say it is off the scale.",
    };

    private ThermometersPonderText() {}
}
