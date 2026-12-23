package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/tesla_coil.py.
public final class TeslaCoilPonderText {

    public static final String HEADER = "Guarding a base with a Tesla coil";
    public static final String[] TEXTS = {
            "A Tesla coil is a resonant transformer on The Factory's grid. Set it touching a source or anything on its network, here a generator.",
            "It needs 100 V or more from the grid. Below that the spark gap will not break down, and the coil stays unpowered.",
            "Fed, it charges its top-load in one second, drawing about a kilowatt at 120 V. Once full it draws only a trickle while it waits.",
            "A charged coil arcs into the nearest hostile mob within eight blocks, walls or no walls, for six points of lightning damage, then charges again. It leaves players and animals alone.",
            "Goggles show the voltage reaching the coil, how full its charge is, and whether it is waiting for an enemy.",
    };

    private TeslaCoilPonderText() {}
}
