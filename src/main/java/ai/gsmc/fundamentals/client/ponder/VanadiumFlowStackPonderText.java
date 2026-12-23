package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/vanadium_flow_stack.py.
public final class VanadiumFlowStackPonderText {

    public static final String HEADER = "Building a vanadium flow battery";
    public static final String[] TEXTS = {
            "A vanadium flow battery keeps its energy in tanks of electrolyte and its power in cell stacks. Stacks laid end to end along their axis are one line, wired in series, up to eight to a line.",
            "Each stack is eighty cells, 112 V at half charge, rising as it charges and falling as it empties. Each takes or gives up to 30 kW, so more stacks give more volts and more power.",
            "Set a tank against each end of the line: one holds the positive side, the other the negative, the same vanadium sulfate in both. Each millibucket of the smaller side stores 42 Wh. A heated mixer makes the electrolyte from vanadium pentoxide, oxalic acid, sulfuric acid and water.",
            "The charge rides in the electrolyte. Pipe some away and its share of the charge goes with it; fresh electrolyte comes in discharged and only dilutes what is there.",
            "It charges and gives power back as a cell bank does: from a source at more volts than its own, and to its network when it is the highest source there. Three quarters of what goes in comes back out.",
            "A redstone signal on any stack holds its output, and a comparator reads its charge. Goggles show the stacks in the line, the electrolyte at each end, and the charge.",
    };

    private VanadiumFlowStackPonderText() {}
}
