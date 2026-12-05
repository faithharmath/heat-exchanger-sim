// basic properties and equations for a fluid
// allows us to create a process and hotWater object with their respective properties
public class Fluid_Properties {

    private double mu;                          // Viscosity: Pa * s
    private double rho;                         // Density: kg / m^3
    private double M_flow;                      // Mass Flow In: kg / s
    private double T_in;                        // Inlet Temperature: ºC
    private double Cp;                          // Heat Capacity: J / kg ºC
    private double k;                           // Thermal Conductivity: W / m * K
    private double fouling_resistance;          // Fouling Resistance: m^2 * K / W


    // constructor method
    public Fluid_Properties(double mu, double rho, double M_flow, double T_in, double Cp, double k, double fouling_resistance){
        this.mu = mu;
        this.rho = rho;
        this.M_flow = M_flow;
        this.T_in = T_in;
        this.Cp = Cp;
        this.k = k;
        this.fouling_resistance = fouling_resistance;
    }

    // copy constructor
    public Fluid_Properties(Fluid_Properties source){
        this.mu = source.mu;
        this.rho = source.rho;
        this.M_flow = source.M_flow;
        this.T_in = source.T_in;
        this.Cp = source.Cp;
        this.k = source.k;
        this.fouling_resistance = source.fouling_resistance;
    }

    //getter methods
    public double getMu(){ return this.mu; }
    public double getRho(){ return this.rho; }
    public double getM_flow(){ return this.M_flow; }
    public double getT_in(){ return this.T_in; }
    public double getCp(){ return this.Cp; }
    public double getK(){ return this.k; }
    public double getFouling_resistance() { return this.fouling_resistance; }
    public double getC() { return (this.M_flow*this.Cp); }      // heat capacity rate - equation 30

    // Setter method
    public Boolean setM_flow (double M_Flow_new){
        boolean change_made = false;
        if (M_Flow_new >= 0){                                    // the ranges for allowable mass flows
            this.M_flow = M_Flow_new;                           // set new M_Flow
            change_made=true;                                   // Return true boolean to say we made the change
        }
        return change_made;                                     // this executes if M_Flow_new fails the error check, returns false because we don't change
    }






    //========================================================================================================
    //                                    Fluid Property Calculations
    //========================================================================================================

    // velocity and Reynolds number depend on the passage, so they are calculated in Passage

    // Prandtl number (dimensionless) - equation 8
    // Blindly completes the calculation
    public double Pr (){
        return (this.Cp * this.mu) / this.k ;
    }

}
