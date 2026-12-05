// the complete exchanger: combines the geometry with an inner pipe passage and an annulus passage
// the passages do their own heat transfer and pressure drop calculations; this class combines them into the exchanger's performance and cost
public class Complete_Exchanger {
    private boolean hotWaterInAnnulus;      // if true: process fluid in the inner pipe, hot water in the annulus,
    private HeatExchanger_Geometry geometry;
    private InnerPipe inner;                // contents and geometry of inner pipe region
    private Annulus annulus;                // contents and geometry of annular region
                                            // if false: process fluid in the annulus, hot water in the inner pipe,
    private double C_min;
    private double C_max;
    private double C_r;
    private double u_0;
    private double NTU;
    private double eps;
    private double q;                       // heat transfer rate (W)
    private double t_p_out;                 // process fluid outlet temperature (ºC)
    private double t_w_out;                 // hot water outlet temperature (ºC)
    private double dt_min;                  // minimum approach temperature (ºC)

    // constructor
    public Complete_Exchanger (HeatExchanger_Geometry geometry, Fluid_Properties process, Fluid_Properties hotWater, boolean hotWaterInAnnulus){
        if (geometry == null || process == null || hotWater == null)  System.exit(0);       // basic error check that they exist
        this.geometry = geometry.clone();                                                   // clone() keeps the parallel or counter-current child class
        this.hotWaterInAnnulus = hotWaterInAnnulus;
        if (hotWaterInAnnulus==true) {                                                      // each passage copies its fluid and calculates its own results
            this.inner = new InnerPipe(process, this.geometry);
            this.annulus = new Annulus(hotWater, this.geometry);
        } else {
            this.inner = new InnerPipe(hotWater, this.geometry);
            this.annulus = new Annulus(process, this.geometry);
        }
        this.calculate();                                                                   // calling this completes all the calculations to set all the instance variables
    }

    // copy constructor
    public Complete_Exchanger (Complete_Exchanger source) {
        if (source == null) System.exit(0);

        this.geometry = source.geometry.clone();
        this.inner = new InnerPipe(source.inner);
        this.annulus = new Annulus(source.annulus);
        this.hotWaterInAnnulus = source.hotWaterInAnnulus;
        this.C_min = source.C_min;                                                          // copy the stored results instead of recalculating them
        this.C_max = source.C_max;
        this.C_r = source.C_r;
        this.u_0 = source.u_0;
        this.NTU = source.NTU;
        this.eps = source.eps;
        this.q = source.q;
        this.t_p_out = source.t_p_out;
        this.t_w_out = source.t_w_out;
        this.dt_min = source.dt_min;
    }

    // getter
    public Fluid_Properties getInner_Fluid()   {
        return this.inner.getFluid();
    }
    public Fluid_Properties getAnnular_Fluid() {
        return this.annulus.getFluid();
    }
    public HeatExchanger_Geometry getGeometry() {
        return this.geometry.clone();
    }
    public boolean isHotWaterInAnnulus() {
        return this.hotWaterInAnnulus;
    }
    public double getQ()       {
        return this.q;
    }
    public double getT_p_out() {
        return this.t_p_out;
    }
    public double getT_w_out() {
        return this.t_w_out;
    }
    public double getDt_min()  {
        return this.dt_min;
    }

    // setter: changes the hot water mass flow and recalculates the exchanger's performance
    public boolean setM_flow_hotWater(double M_flow_new){
        boolean changed;
        if (this.hotWaterInAnnulus == true) changed = this.annulus.setM_flow(M_flow_new);
        else                                changed = this.inner.setM_flow(M_flow_new);
        if (changed == true) this.calculate();      // recalculate the u_0, NTU, eps, q, t_p_out, etc. all depend on the new h and C_w
        return changed;
    }







    //========================================================================================================
    //                                    Heat Transfer Calculations
    //========================================================================================================

    // overall heat transfer coefficient (W/m^2 K) - equations 28 and 29
    // each passage supplies its own convection and fouling resistances, the geometry supplies the wall resistance
    private double calculate_u_0 () {
        double r_total = this.inner.r_conv() + this.inner.r_foul() + this.geometry.r_wall() + this.annulus.r_foul() + this.annulus.r_conv();
        return 1 / r_total;
    }

    // calculate the number of transfer units - equation 34
    private double calculateNTU (){
        return ((this.geometry.a_O() * this.u_0) / this.C_min) ;
    }

    // call this method within the constructor, it calculates and stores every exchanger result once when the object is created
    private void calculate(){
        // void return type because we just want to set the values for the instance variables, we are not returning anything from this method
        Fluid_Properties process;
        Fluid_Properties hotWater;
        if (this.hotWaterInAnnulus == true) {          // process fluid in the inner pipe, hot water in the annulus
            process  = this.inner.getFluid();
            hotWater = this.annulus.getFluid();
        } else {                                       // hot water in the inner pipe, process fluid in the annulus
            process  = this.annulus.getFluid();
            hotWater = this.inner.getFluid();
        }

        double C_p = process.getC();                                          // equation 30
        double C_w = hotWater.getC();                                         // equation 30
        this.C_min = Math.min(C_p, C_w);                                // equation 31
        this.C_max = Math.max(C_p, C_w);                                // equation 32
        this.C_r = this.C_min / this.C_max;                             // equation 33
        this.u_0 = this.calculate_u_0();                                // equations 28 and 29
        this.NTU = this.calculateNTU();                                 // equation 34
        this.eps = this.geometry.effectiveness(this.NTU, this.C_r);     // the geometry's child class (parallel or counter-current) picks the right equation
        this.q = this.eps * this.C_min * (hotWater.getT_in() - process.getT_in());   // equation 37
        this.t_p_out = process.getT_in() + this.q / C_p;                      // equation 38
        this.t_w_out = hotWater.getT_in() - this.q / C_w;                      // equation 39
        this.dt_min = this.geometry.minApproach(hotWater.getT_in(), this.t_w_out, process.getT_in(), this.t_p_out);  // equation 40 or 41, chosen by the geometry's child class
    }



    //========================================================================================================
    //                                    Pressure Drop Calculation
    //========================================================================================================

    // returns the inner pipe pressure drop at [0] and the annulus pressure drop at [1] (Pa)
    public double[] calculate_P(){
        return new double[] { this.inner.getDeltaP(), this.annulus.getDeltaP() };
    }



    //========================================================================================================
    //                                    Cost Estimation Calculations
    //========================================================================================================
    private static final double N_EFF    = 0.7;                 // pump efficiency
    private static final double H_YEAR   = 8000;                // annual operating time (h/Yr)
    private static final double E_PRICE  = 0.12;                // electricity price ($/kWh)
    private static final double C_MODULE = 11000;               // installed cost of one module ($)
    private static final double CRF      = 0.18;                // annualisation factor for capital cost

    // pump electrical power for one passage (W): pressure drop * volumetric flow rate / pump efficiency - equation 47
    public static double p_electric(double del_P, double Q){
        return del_P * Q / N_EFF; }

    // annual pumping cost for one passage ($/Yr): convert W to kW, then multiply by operating hours and electricity price - equation 48
    public static double c_pump(double p_electric){
        return p_electric / 1000 * H_YEAR * E_PRICE; }

    // total annual cost ($/Yr): annualised capital cost + pumping cost for both passages - equation 49
    public double calculateC_annual(){
        double c_capital = this.geometry.getN() * CRF * C_MODULE;                       // equation 46
        double c_pump_inner   = c_pump(p_electric(this.inner.getDeltaP(),   this.inner.volumetricFlow()));
        double c_pump_annular = c_pump(p_electric(this.annulus.getDeltaP(), this.annulus.volumetricFlow()));
        return c_capital + c_pump_inner + c_pump_annular; }
}
