package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/flotation_cell.py.
public final class FlotationCellPonderText {

    public static final String HEADER = "Floating a concentrate in a bank of flotation cells";
    public static final String[] TEXTS = {
            "Flotation cell blocks fill a box. Its short side, two to four blocks, is the width of one cell, and it stands two to four deep; its long side holds whole cells, up to eight to a bank. A box with a block missing floats nothing.",
            "A Mechanical Mixer on top of each cell is its impeller drive, on a standpipe down into the pulp. Turning, the impeller draws air down the pipe and shears it into bubbles, so no blower is needed. A mixer meshes like a cogwheel, so one cogwheel between two mixers turns both.",
            "The faster the impellers turn the quicker the ore goes through: an item every four seconds at 32 RPM.",
            "Each turning cell floats half of what reaches it, so two cells recover three parts in four of what a mineral can give and four cells fifteen in sixteen. A cell whose mixer stands still adds nothing.",
            "Pipe water and the collector oil into any cell. Galena wants creosote, graphite kerosene and bastnasite naphthenic acid. Each item takes 125 mB of water and its dose of oil; the wrong oil stops the bank until it is pumped back out.",
            "Tip the ore in at any cell, by hand, funnel or chute. The oil coats the one mineral wanted, which rides the bubbles up into the froth and over the weir into the launder, the trough along the bank's north side (west, if the bank runs north and south); the rest of the rock sinks and leaves with the tailings.",
            "Draw the concentrate off below the launder with a funnel, or from any face of any cell. The bank holds two stacks of it, and stops when they are full.",
            "Goggles on any cell give the bank's length, the water and oil it holds, the ore and concentrate, and how many items have floated and how many gone to the tailings.",
    };

    private FlotationCellPonderText() {}
}
