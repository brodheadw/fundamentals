package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/blast_door.py.
public final class BlastDoorPonderText {

    public static final String HEADER = "Running a blast door";
    public static final String[] TEXTS = {
            "A blast door is placed whole from one item, a three by three doorway, so all nine places must be clear. Breaking any part takes the whole door down.",
            "Its bottom middle block is the drive. Connect it to TFMG's electric network: while the grid gives it 50 volts or more the leaves slide apart, taking three seconds, and when the grid is cut its accumulator shuts them. Redstone and hands do nothing.",
            "Before the leaves move, the locks unseal for a second and vent steam at the seam. Closing leaves push anyone in the doorway out to the nearer side.",
            "An alarm tube hung under a ceiling blinks red while any blast door within 16 blocks unseals or runs.",
            "Goggles on the door show whether it is open, shut or moving, the voltage it gets, and how far the leaves have travelled.",
    };

    private BlastDoorPonderText() {}
}
