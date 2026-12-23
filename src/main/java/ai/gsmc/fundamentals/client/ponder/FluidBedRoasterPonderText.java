package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/fluid_bed_roaster.py.
public final class FluidBedRoasterPonderText {

    public static final String HEADER = "Roasting sulfide concentrate in a fluid-bed roaster";
    public static final String[] TEXTS = {
            "Stack Fluid-Bed Roaster blocks into a shaft, up to six tall. The bottom block is the bed, where the concentrate boils like a liquid in the rising air. It needs at least one block over it, the freeboard, where the fines finish burning, or it roasts nothing.",
            "A lit Blaze Burner or Firebox under the bed brings it up to heat. Each sulfide has its own roasting heat: chalcopyrite 600 \u00b0C, chalcocite, covellite and bornite 680 \u00b0C, pyrite 850 \u00b0C, sphalerite 950 \u00b0C. A kindled blaze burner reaches 1,000 \u00b0C; a smouldering or fading one is too cool.",
            "Pipe air into the bed block. It holds the bed up and burns the sulfur: 250 mB an item, 500 mB for pyrite. Without it the bed slumps and nothing roasts.",
            "Put the concentrate in by hand, funnel or chute, on any block of the shaft. The bed roasts two items a second.",
            "The calcine comes out of the bed block only: zinc oxide from sphalerite, copper calcine from the copper sulfides, hematite from pyrite. Now and then sphalerite also leaves calomel, the mercury it carried.",
            "The sulfur dioxide is drawn off the top block, 125 mB an item and 250 mB for pyrite. Send it to an acid plant. If the gas or the calcine is not taken away, the roaster stops when it is full.",
            "Once the sulfide is burning, its own heat holds the bed near 1,000 \u00b0C with no fuel, as a real zinc roaster runs on its feed's sulfur. Starve it and it cools until nothing in it will roast.",
            "Goggles on any block show the bed's heat, the air and gas it holds, the feed and calcine, and warn when the bed has no freeboard.",
    };

    private FluidBedRoasterPonderText() {}
}
