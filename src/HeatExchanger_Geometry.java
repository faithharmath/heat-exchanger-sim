// abstract parent class: holds the physical geometry shared by every exchanger
// the child classes (ParallelExchanger, CounterCurrentExchanger) have the expressions that depend on the flow arrangement
public abstract class HeatExchanger_Geometry {

    private int n;                      // Number of hairpin modules
    private double l_Leg;               // Length of one straight leg (meters)
    private double dInner_In;           // Inside diameter of inner pipe (meters)
    private double dInner_Out;          // Outside diameter of inner pipe (meters)
    private double dOuter_In;           // Inside diameter of outer pipe (meters)
    private double k=45;                // Pipe wall thermal conductivity (W/m K)
    private double eps_r = 0.000045;    // Pipe wall roughness (meters)

    // Constructor method
    public HeatExchanger_Geometry(int n, double l_Leg, double dInner_In, double dInner_Out, double dOuter_In) {
        this.n = n;
        this.l_Leg = l_Leg;
        this.dInner_In = dInner_In;
        this.dInner_Out = dInner_Out;
        this.dOuter_In = dOuter_In;
    }

    // Copy constructor
    // called by the child classes' copy constructors through super(source)
    public HeatExchanger_Geometry(HeatExchanger_Geometry source) {
        if (source == null) System.exit(0);
        this.n = source.n;
        this.l_Leg = source.l_Leg;
        this.dInner_In = source.dInner_In;
        this.dInner_Out = source.dInner_Out;
        this.dOuter_In = source.dOuter_In;
        this.k=source.k;
        this.eps_r=source.eps_r;
    }

    // Getter methods
    public int getN() { return this.n; }
    public double getL_Leg() { return this.l_Leg; }
    public double getdInner_In() { return this.dInner_In; }
    public double getdInner_Out() { return this.dInner_Out; }
    public double getdOuter_In() { return this.dOuter_In; }
    public double getK() { return this.k; }
    public double getEps_r() { return this.eps_r; }







    //========================================================================================================
    //                                    Exchanger Geometry Calculations
    //========================================================================================================


    // Total straight leg length (m) - equation 1
    public double lStraightTotal() {
        return 2 * this.n * this.l_Leg;
    }

    // Heat transfer area (m^2) - equation 5
    public double a_O() {
        return Math.PI * this.dInner_Out * lStraightTotal();
    }

    // Diameter ratio (dimensionless) - equation 14
    public double alpha() {
        return this.dInner_Out / this.dOuter_In;
    }

    // Pipe wall conduction resistance (m^2 K/W) - equation 25
    public double r_wall() {
        return (this.dInner_Out * Math.log(this.dInner_Out / this.dInner_In)) / (2 * this.k);
    }

    // Total loss coefficient (dimensionless), same for both passages - equation 44
    public double k_total() {
        return 1.5 * (1 + this.n) + 2 * Math.max(0, this.n - 1);
    }





    //========================================================================================================
    //                          Methods to be Overridden (implemented by child classes)
    //========================================================================================================

    // returns a copy of this geometry as the correct child class
    // needed because an abstract class cannot be copied with "new HeatExchanger_Geometry(source)"
    public abstract HeatExchanger_Geometry clone();

    // effectiveness (dimensionless) - equation 35 (parallel) or 36 (counter-current)
    public abstract double effectiveness(double NTU, double C_r);

    // minimum approach temperature (ºC) - equation 40 (parallel) or 41 (counter-current)
    public abstract double minApproach(double t_w_in, double t_w_out, double t_p_in, double t_p_out);
}
