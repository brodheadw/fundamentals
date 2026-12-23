package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/flywheel_store.py.
public final class FlywheelStorePonderText {

    public static final String HEADER = "Storing rotation in a flywheel";
    public static final String[] TEXTS = {
            "A flywheel store is a 1,360 kg steel wheel on a slipping clutch, its shaft through the frame along one horizontal axis.",
            "Turn the shaft faster than the wheel and the clutch slips, dragging the wheel up to speed. While it slips it is a stress impact of 32 per RPM, and about half of what the shaft gives is lost as heat in the clutch.",
            "Once the wheel catches up the clutch locks, and the shaft carries only the bearings, under one stress unit per RPM.",
            "Take the drive away and the wheel turns the shaft at its own speed, with a capacity of 32 per RPM. It slows as the load takes its energy, stepping its speed down once a second.",
            "It holds \u00bdI\u03c9\u00b2: 51 kJ, about 14 Wh, at 256 RPM. Its bearings bleed a little away even with nothing on the shaft.",
            "A comparator reads its energy as a share of what it holds at 256 RPM. Goggles show the wheel's speed, its charge, and the power it is taking or giving.",
    };

    private FlywheelStorePonderText() {}
}
