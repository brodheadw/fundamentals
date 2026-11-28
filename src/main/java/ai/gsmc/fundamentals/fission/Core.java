package ai.gsmc.fundamentals.fission;

/**
 * A pressurised-water reactor's core and primary circuit, lumped: point kinetics with one group of delayed neutrons, reactivity from
 * the fuel's enrichment and leakage, the control rods, Doppler and moderator feedback, boiling and xenon-135; the decay heat of the
 * fission products; the fuel and the coolant as two heat capacities; the pumps' flow, the steam generator's draw, and the trips.
 * Neutrons, heat and the decay heat run on real seconds: decay heat is energy the plant must carry away, and hurrying it would make
 * less of it. Iodine and xenon, which are only reactivity, run on the world's clock, a day in twenty minutes, so a xenon transient
 * plays out in game hours as it does in real ones.
 * Reactivity is a fraction (1 pcm is 1e-5); temperatures °C; power in watts.
 */
public final class Core {

    // ---- the design: a 75 MW(t) core of 25 half-height 17x17 assemblies, 1.07 m square and 2 m high, 7.1 t of UO2 ------------------
    public static final int SLOTS = 25, RODS = 9;
    public static final double RATED = 75e6;
    /** Assembly pitch, active height, reflector savings and migration area, cm and cm². */
    static final double PITCH = 21.4, HEIGHT = 200, SAVINGS = 8, MIGRATION = 60;
    /** k-infinity of fresh 4.5 % fuel in water and of fuel at the end of its life. */
    static final double K_FRESH = 1.2535, K_SPENT = 1.2118;

    // ---- kinetics: U-235's delayed fraction (falling toward plutonium's as the fuel burns), one-group decay constant, generation time
    public static final double BETA_FRESH = 0.0065, BETA_SPENT = 0.0052;
    static final double LAMBDA = 0.0767, GENERATION = 2.0e-5;
    /** The start-up source (Cf-252 or Sb-Be) as a fission rate relative to full power, per second. */
    static final double SOURCE = 1.5e-6;

    // ---- feedback, per kelvin and per unit void fraction; boron-free, so the moderator coefficient is strongly negative hot, -40 pcm/K
    // at 300 °C, and near nothing cold, where water's density hardly changes with temperature: it grows with the temperature ------------
    public static final double DOPPLER = -2.5e-5, MODERATOR = -40e-5, VOID = -0.20;

    // ---- xenon: yields, decay constants (per real second), the absorption rate at full flux, neutrons per fission -----------------
    static final double GAMMA_I = 0.0639, GAMMA_XE = 0.00237, LAMBDA_I = 2.87e-5, LAMBDA_XE = 2.09e-5, SIGMA_PHI = 7.95e-5, NU = 2.43;
    /** The world's clock: twenty minutes a day. */
    public static final double WORLD = 72;

    // ---- decay heat after long operation: four groups fitted to the ANS standard, 6.7 % at shutdown, 1.3 % an hour on, 0.5 % a day on
    static final double[] DECAY_SHARE = {0.025, 0.020, 0.016, 0.006}, DECAY_TIME = {30, 600, 20_000, 300_000};

    // ---- heat: 7.1 t of UO2 and its cladding; 25 t of primary water at 155 bar ------------------------------------------------------
    static final double FUEL_HEAT = 2.3e6, FUEL_TO_COOLANT = 2.5e5, COOLANT = 25_000, CP = 5_500;
    /** Primary flow at full pump speed, kg/s: 75 MW across a 34 K rise from 292 to 326 °C. And what natural circulation keeps up. */
    public static final double FLOW = 413, NATURAL = 0.05;
    /** The steam generator's UA, W/K: 75 MW across the 29 K between a 309 °C mean and 280 °C saturated steam. */
    static final double SG_UA = 2.6e6;
    public static final double STEAM_SATURATION = 280, PRESSURE = 155, RELIEF_SATURATION = 347, LATENT = 930e3;
    /** Where the cladding fails (10 CFR 50.46's peak) and where the fuel melts. */
    public static final double CLADDING_LIMIT = 1204, FUEL_MELT = 2865;
    /** Rod speeds: a drive at 72 steps a minute takes 105 s to travel 228 steps; tripped, the rods fall in in about 2.2 s. */
    static final double DRIVE = 1 / 105.0, DROP = 1 / 2.2;
    /** The charging pumps' make-up, kg/s. */
    static final double CHARGING = 5;
    /** Past the cladding limit its zirconium burns in the steam, 6.5 MJ for each of the core's 2 t, at a few megawatts. */
    static final double ZIRCONIUM = 13e9, OXIDATION = 3e6;

    public enum Trip { NONE, MANUAL, HIGH_FLUX, HIGH_TEMPERATURE, LOW_FLOW, HIGH_PRESSURE, CORE_DAMAGE }

    // ---- the inputs, set by the reactor before each step ---------------------------------------------------------------------------
    public int assemblies;
    public double burnup, rodWorth, rodDemand = 1;
    /** The pumps' speed, 0 to 1, from the power they are given. */
    public double pumpDemand;
    /** The most the secondary side can take this step, W: limited by feedwater and room for steam. */
    public double sgLimit;

    // ---- the state -----------------------------------------------------------------------------------------------------------------
    /** Fission power relative to rated, and the delayed-neutron precursors in the same units. */
    public double n, precursors;
    public double fuel = 20, coolant = 20, mass = COOLANT, flow = NATURAL, rods = 1;
    public double iodine, xenon;
    public final double[] decay = new double[4];
    public Trip trip = Trip.NONE;
    public boolean damaged, melted, exploded;
    /** The rod control system's withdrawal block: on a short period, on overpower or a hot leg near its trip, the rods stop coming out. */
    public boolean rodStop;
    private double lastN;
    /** Out: what went to the steam generator in the last step, W; the reactivity, and its parts, for the readouts. */
    public double toSteam, reactivity, rodReactivity, xenonReactivity, feedback, peakFuel = 20;
    /** What heat the cladding's zirconium has yet to give up burning in steam, J. */
    public double zirconium = ZIRCONIUM;

    public double fissionPower() { return n * RATED; }
    public double decayHeat() { return decay[0] + decay[1] + decay[2] + decay[3]; }
    public double thermalPower() { return fissionPower() + decayHeat(); }

    public double beta() {
        return BETA_FRESH + (BETA_SPENT - BETA_FRESH) * burnup;
    }

    /** k-effective of the loaded fuel, cold and clean, with no rods: k-infinity times the chance a neutron does not leak out. */
    public static double kFuel(int assemblies, double burnup) {
        if (assemblies <= 0) return 0;
        double side = PITCH * Math.sqrt(assemblies) + 2 * SAVINGS, height = HEIGHT + 2 * SAVINGS;
        double buckling = 2 * Math.pow(Math.PI / side, 2) + Math.pow(Math.PI / height, 2);
        return (K_FRESH + (K_SPENT - K_FRESH) * burnup) / (1 + MIGRATION * buckling);
    }

    /** The rods' integral worth curve: little at the ends of their travel, most through the middle of the core. */
    public static double rodShape(double inserted) {
        return inserted - Math.sin(2 * Math.PI * inserted) / (2 * Math.PI);
    }

    /** The void left as the coolant boils away. */
    public double voidFraction() {
        return Math.clamp(1 - mass / COOLANT, 0, 1);
    }

    public double rho() {
        double k = kFuel(assemblies, burnup);
        if (k <= 0) return -1;
        rodReactivity = -rodWorth * rodShape(rods);
        xenonReactivity = -SIGMA_PHI * xenon / NU;
        double t = Math.min(coolant, RELIEF_SATURATION);
        feedback = DOPPLER * (fuel - 20) + MODERATOR / 300 * (t * t - 400) / 2 + VOID * voidFraction();
        return (k - 1) / k + rodReactivity + xenonReactivity + feedback;
    }

    /** Hot and cold leg temperatures from the mean and the flow. */
    public double hotLeg() { return coolant + toCoolant() / (2 * flow * FLOW * CP); }
    public double coldLeg() { return coolant - toCoolant() / (2 * flow * FLOW * CP); }

    /** Pressure in the primary, bar: cold it sits on the residual heat removal system's 25; hot the pressuriser holds 155 until it relieves. */
    public double pressure() {
        if (coolant < 260) return 25 + (Math.max(coolant, 20) - 20) / 240 * (PRESSURE - 25);
        return PRESSURE + Math.max(0, coolant - 320) / (RELIEF_SATURATION - 320) * 5;
    }

    /** Departure from nucleate boiling: the heat flux a channel carries before a steam film blankets the rods, falling with the flow. */
    public boolean dnb() {
        return thermalPower() > RATED * 1.3 * Math.pow(flow, 0.8);
    }

    double heatTransfer() {
        double h = FUEL_TO_COOLANT * (dnb() ? 0.08 : 1);
        double level = mass / COOLANT;
        // the core's top is uncovered once half the inventory has boiled away, and dry at a fifth: steam carries off next to nothing
        return level < 0.5 ? h * Math.max(0.001, (level - 0.2) / 0.3) : h;
    }

    private double toCoolant() {
        return heatTransfer() * (fuel - coolant);
    }

    /** Sets every slow variable to its steady value at the present power, as if the core had run there for weeks. */
    public void settle() {
        double flux = n * fluxFactor();
        iodine = GAMMA_I * flux / LAMBDA_I;
        xenon = (GAMMA_I + GAMMA_XE) * flux / (LAMBDA_XE + SIGMA_PHI * flux);
        for (int i = 0; i < 4; i++) decay[i] = DECAY_SHARE[i] * fissionPower();
        precursors = beta() * n / (GENERATION * LAMBDA);
    }

    /** The flux in the fuel relative to a full core at rated power: a smaller load runs each assembly harder. */
    double fluxFactor() {
        return assemblies <= 0 ? 0 : (double) SLOTS / assemblies;
    }

    /** Advances the core by {@code dt} real seconds. */
    public void step(double dt) {
        // the rods: dropped on a trip, driven toward the demand otherwise, but not withdrawn while the power climbs on a period
        // shorter than 30 s, stands above 103 %, or the hot leg is within 8 K of its trip
        double rate = lastN > 1e-12 && n > 1e-12 ? Math.log(n / lastN) / dt : 0;
        lastN = n;
        rodStop = rate > 1 / 30.0 || n > 1.03 || hotLeg() > 335;
        if (trip != Trip.NONE) rods = Math.min(1, rods + DROP * dt);
        else rods += Math.clamp(rodDemand - rods, rodStop ? 0 : -DRIVE * dt, DRIVE * dt);
        // the pumps coast down on their flywheels over some seconds; natural circulation keeps a little flow without them
        double target = Math.max(NATURAL, Math.clamp(pumpDemand, 0, 1));
        flow += (target - flow) * Math.min(1, dt / 8);
        double beta = beta(), q = 0, h = dt;
        double startFuel = fuel;
        double rho = rho();
        // the kinetics are stiff: step exactly through the 2x2 linear system, finer while it runs away
        int steps = 1;
        double fast = Math.abs(rho - beta) / GENERATION;
        if (rho > beta * 0.9) steps = (int) Math.min(4000, Math.ceil(fast * dt / 0.3) + 1);
        h = dt / steps;
        for (int s = 0; s < steps; s++) {
            if (assemblies <= 0) {
                n = 0;
                precursors = 0;
            } else {
                kinetics(rho, beta, h);
            }
            double heat = n * RATED + decayHeat();
            if (fuel >= CLADDING_LIMIT && zirconium > 0) {
                double burning = Math.min(zirconium / h, OXIDATION);
                zirconium -= burning * h;
                heat += burning;
            }
            double transfer = toCoolant();
            fuel += (heat - transfer) * h / FUEL_HEAT;
            double sg = 0;
            double ts = Math.min(STEAM_SATURATION, coolant - 5);
            if (ts >= 100) sg = Math.min(SG_UA * Math.pow(Math.max(flow, NATURAL), 0.8) * (coolant - ts), Math.max(0, sgLimit));
            double loss = 50e3 * (coolant - 20) / 290;
            coolant += (transfer - sg - loss) * h / (Math.max(mass, 1000) * CP);
            if (coolant > RELIEF_SATURATION) {
                // the pressuriser's relief valves lift and the coolant boils away
                mass = Math.max(0, mass - (coolant - RELIEF_SATURATION) * Math.max(mass, 1000) * CP / LATENT);
                coolant = RELIEF_SATURATION;
            }
            // the charging pumps of the chemical and volume control system make up what is lost, while they have power
            if (coolant < RELIEF_SATURATION && pumpDemand > 0.5) mass = Math.min(COOLANT, mass + CHARGING * h);
            q += sg * h;
            peakFuel = Math.max(peakFuel, fuel);
            rho = rho();
        }
        reactivity = rho;
        toSteam = q / dt;
        // xenon on the world's clock
        double world = dt * WORLD, flux = n * fluxFactor();
        iodine += (GAMMA_I * flux - LAMBDA_I * iodine) * world;
        xenon += (GAMMA_XE * flux + LAMBDA_I * iodine - (LAMBDA_XE + SIGMA_PHI * flux) * xenon) * world;
        xenon = Math.max(0, xenon);
        for (int i = 0; i < 4; i++) decay[i] += (DECAY_SHARE[i] * n * RATED - decay[i]) * Math.min(1, dt / DECAY_TIME[i]);
        // what the reactor protection system watches
        if (trip == Trip.NONE) {
            if (n > 1.18) trip = Trip.HIGH_FLUX;
            else if (hotLeg() > 343) trip = Trip.HIGH_TEMPERATURE;
            else if (n > 0.10 && flow < 0.87) trip = Trip.LOW_FLOW;
            else if (pressure() > 158) trip = Trip.HIGH_PRESSURE;
        }
        if (fuel >= CLADDING_LIMIT && !damaged) {
            damaged = true;
            trip = Trip.CORE_DAMAGE;
        }
        if (fuel >= FUEL_MELT && !melted) {
            melted = true;
            // fuel melted in a power excursion, still under water, fragments and flashes the water to steam: SL-1's steam explosion;
            // melted slowly in an uncovered core it slumps to the vessel's bottom as corium
            exploded = (fuel - startFuel) / dt > 500 && mass > COOLANT / 2;
        }
    }

    private void kinetics(double rho, double beta, double h) {
        // x' = A x with A = [[(rho-beta)/G, lambda], [beta/G, -lambda]]: e^(Ah) from its two real eigenvalues
        double a = (rho - beta) / GENERATION, b = LAMBDA, c = beta / GENERATION, d = -LAMBDA;
        double tr = a + d, det = a * d - b * c, disc = Math.sqrt(Math.max(0, tr * tr - 4 * det));
        double l1 = (tr + disc) / 2, l2 = (tr - disc) / 2;
        double e1 = Math.exp(Math.min(l1 * h, 50)), e2 = Math.exp(Math.max(l2 * h, -700));
        double n0 = n, c0 = precursors;
        if (disc < 1e-12) {
            n = e1 * n0;
            precursors = e1 * c0;
        } else {
            n = (e1 * ((a - l2) * n0 + b * c0) - e2 * ((a - l1) * n0 + b * c0)) / disc;
            precursors = (e1 * (c * n0 + (d - l2) * c0) - e2 * (c * n0 + (d - l1) * c0)) / disc;
        }
        n = Math.max(0, n + SOURCE * h);
        precursors = Math.max(0, precursors);
    }
}
