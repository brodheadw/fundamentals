package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/acid_plant.py.
public final class AcidPlantPonderText {

    public static final String HEADER = "Making the roaster gas into sulfuric acid";
    public static final String[] TEXTS = {
            "Stack Catalyst Beds over a burner to build the converter, and load each bed with one charge of vanadium pentoxide, by hand, funnel or chute.",
            "Each loaded bed takes the gas further: 63 per cent of the dioxide converted with one bed, 88 with two, 95 with three and 97.5 with four. More than four do no more, and what is not converted goes up the stack.",
            "Below 400 \u00b0C the catalyst does not strike. A burner under the bottom bed lights the converter; once it is converting, the reaction's own heat keeps it lit.",
            "Pipe the sulfur dioxide and as much air into the top bed. The converter takes 100 mB of each twice a second.",
            "The sulfur trioxide comes out of the bottom bed. Pipe it to an Absorption Tower.",
            "Trioxide is never put into water, which makes a fog of acid no scrubber catches. Strong acid takes it up instead, so prime the tower with 1,000 mB of sulfuric acid before it will work. It keeps that heel and gives up only what it makes.",
            "Then pipe in water. Each 100 mB of trioxide and 100 mB of water makes 100 mB of acid. Every block of the tower takes trioxide, water and acid on any side and gives acid out above the heel.",
            "Goggles on the converter show whether it is lit, how many beds are loaded and how much of a bed's charge is left; a charge is spent after 25,000 mB of gas. On the tower they show whether it is primed.",
    };

    private AcidPlantPonderText() {}
}
