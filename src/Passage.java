// abstract parent class for flow of the double-pipe exchanger (the inner pipe OR the annulus)
// the equations are different for the inner passage versus the annular passage so they are seperated into child classes
// this has all of the common equations and then the methods to be overridden at the bottom
public abstract class Passage {
    // constants
    private static double RE_LAMINAR_MAX   = 2300;        // laminar equations when Re <= 2300
    private static double RE_TURBULENT_MIN = 10000;       // turbulent equations when Re >= 10000
    private static double PR_MIN = 0.5;                   // valid Pr range for every heat transfer correlation
    private static double PR_MAX = 2000;
    // instance variables for a passage
    private Fluid_Properties fluid;                             // fluid flowing through this passage
    private HeatExchanger_Geometry geometry;                    // geometry of the exchanger this passage belongs to
    private double v;                                           // flow velocity (m/s)
    private double Re;                                          // Reynolds number (dimensionless)
    private double Pr;                                          // Prandtl number (dimensionless)
    private double h;                                           // heat transfer coefficient (W/m^2 K)
    private double f_d;                                         // Darcy friction factor (dimensionless)
    private double deltaP;                                      // pressure drop (Pa)

    // constructor method
    // calculates and stores every passage result once, so later calls just return the stored values
    public Passage(Fluid_Properties fluid, HeatExchanger_Geometry geometry){
        if (fluid == null || geometry == null) System.exit(0);
        this.fluid = new Fluid_Properties(fluid);
        this.geometry = geometry.clone();
        this.calculate();
    }

    // recalculates every stored result from the current fluid; runs in the constructor and after every flow change
    private void calculate(){
        this.v  = this.fluid.getM_flow() / (this.fluid.getRho() * this.area());           // equation 6
        this.Re = (this.fluid.getRho() * this.v * this.d_h()) / this.fluid.getMu();      // equation 7
        this.Pr = this.fluid.Pr();                                                       // equation 8
        this.validate();
        this.h = this.calculate_h();
        this.f_d = this.calculate_f_d();
        this.deltaP = this.calculate_deltaP();
    }

    // changes this passage's mass flow and refreshes every result that depends on it
    public boolean setM_flow(double M_flow_new){
        boolean changed = this.fluid.setM_flow(M_flow_new);             // Fluid_Properties does the >= 0 check
        if (changed == true) this.calculate();                          // Only recalculate all values if the M_flow changed
        return changed;
    }


    // copy constructor - called by the child classes' copy constructors through super(source)
    public Passage(Passage source){
        if (source == null) System.exit(0);
        this.fluid = new Fluid_Properties(source.fluid);
        this.geometry = source.geometry.clone();
        this.v  = source.v;                                     // copy the stored results instead of recalculating them
        this.Re = source.Re;
        this.Pr = source.Pr;
        this.h = source.h;
        this.f_d = source.f_d;
        this.deltaP = source.deltaP;
    }

    // getters
    public Fluid_Properties getFluid() { return new Fluid_Properties(this.fluid); }
    public double getV()  { return this.v; }
    public double getRe() { return this.Re; }
    public double getPr() { return this.Pr; }
    public double getH()  { return this.h; }
    public double getF_d() { return this.f_d; }
    public double getDeltaP() { return this.deltaP; }
    // for the child classes' equations - returns the reference, which is safe because the geometry has no setters (it cannot be changed)
    protected HeatExchanger_Geometry getGeometry() { return this.geometry; }





    //========================================================================================================
    //                          Methods to be Overridden (implemented by child classes)
    //========================================================================================================

    // returns a copy of this passage as the correct child class
    public abstract Passage clone();

    // flow area (m^2)
    protected abstract double area();

    // hydraulic diameter (m)
    protected abstract double d_h();

    // ratio of the heat transfer reference area (outside of the inner pipe) to this passage's heat transfer surface
    // multiplies this passage's convection and fouling resistances (equations 23, 24, 26, 27)
    // default of 1: the annulus surface IS the outside of the inner pipe (equations 26, 27), so Annulus uses this as is
    // InnerPipe overrides it with d_inner,out / d_inner,in (equations 23, 24)
    protected double areaRatio(){ return 1; }

    // Nusselt number for laminar and turbulent flow (dimensionless)
    protected abstract double Nu_laminar();
    protected abstract double Nu_turbulent();

    // Darcy friction factor for laminar flow (dimensionless)
    protected abstract double f_d_laminar();







    //========================================================================================================
    //                              Shared Calculations (same for both passages)
    //========================================================================================================

    // check that the correlations are valid for this the geometry, reject any transition regime
    // this runs before any of the calculations are done
    private void validate(){
        // check PR is within limits
        if (this.Pr < PR_MIN || this.Pr > PR_MAX) {
            throw new IllegalArgumentException("Prandtl number outside [0.5, 2000]: Pr = " + this.Pr);
            }
        // check RE is within limits
        if (this.Re > RE_LAMINAR_MAX && this.Re < RE_TURBULENT_MIN) {
            throw new IllegalArgumentException("Flow in transition regime: Re = " + this.Re);
        }
    }

    // flow regime - validate() has already rejected the transition regime, so it can only be laminar (if < RE_LAMINAR_MAX),
    // return true, and if not it must be turbulent, return false
    private boolean isLaminar(){
        if (this.Re <= RE_LAMINAR_MAX) return true;
        else return false;
    }

    // Nusselt number for the current flow regime
    private double Nu(){
        if (isLaminar() == true) return Nu_laminar();
        else return Nu_turbulent();
    }

    // heat transfer coefficient (W/m^2 K) - equations 13 and 22, calculated once in the constructor
    // same for either turbulent or laminar regime, just Nu changes
    private double calculate_h(){
        return (Nu() * this.fluid.getK()) / d_h();
    }

    // convection resistance (m^2 K/W) - equations 23 and 27
    public double r_conv(){
        return areaRatio() / this.h;
    }

    // fouling resistance (m^2 K/W) - equations 24 and 26
    public double r_foul(){
        return areaRatio() * this.fluid.getFouling_resistance();
    }

    // Darcy friction factor for turbulent flow, same form for both passages (dimensionless) - equation 43
    private double f_d_turbulent(){
        return Math.pow(-1.8 * Math.log10(Math.pow(this.geometry.getEps_r() / (3.7 * d_h()), 1.11) + 6.9 / this.Re), -2);
    }

    // Darcy friction factor for the current flow regime
    private double calculate_f_d(){
        if (isLaminar() == true) return f_d_laminar();
        else return f_d_turbulent();
    }

    // pressure drop (Pa) - equation 45
    private double calculate_deltaP(){
        return (this.f_d * (this.geometry.lStraightTotal() / d_h()) + this.geometry.k_total()) * this.fluid.getRho() * Math.pow(this.v, 2) / 2; }

    // volumetric flow rate (m^3/s) - the (m_dot / rho) term in equation 47
    public double volumetricFlow(){
        return this.fluid.getM_flow() / this.fluid.getRho();
    }
}
