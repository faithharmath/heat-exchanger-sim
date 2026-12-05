// the annulus passage: the fluid flows between the inner pipe and the outer pipe
public class Annulus extends Passage {

    // constructor
    public Annulus(Fluid_Properties fluid, HeatExchanger_Geometry geometry){
        super(fluid, geometry);
    }

    // copy constructor
    public Annulus(Annulus source){
        super(source);
    }

    @Override
    public Passage clone(){ return new Annulus(this); }



    //========================================================================================================
    //                                     Annulus Geometry
    //========================================================================================================

    // annulus flow area (m^2) = pi/4 * (dOuter_in^2-dInner_out^2) - equation 3
    @Override
    protected double area(){
        return (Math.PI/4 * (Math.pow(getGeometry().getdOuter_In(), 2) - Math.pow(getGeometry().getdInner_Out(), 2))); }

    // annulus hydraulic diameter (m) - equation 4
    @Override
    protected double d_h(){ return getGeometry().getdOuter_In() - getGeometry().getdInner_Out(); }

    // areaRatio() is not overridden: the annulus resistances are already based on the outside of the inner pipe,
    // so the default of 1 from Passage applies (equations 26, 27)



    //========================================================================================================
    //                                    Equations for Annular Region
    //========================================================================================================

    // laminar equations


    // Nusselt number for laminar flow, interpolated from the table - equation 15
    private static double[] ALPHA_TABLE = {0.05, 0.10, 0.25, 0.50, 1.00};
    private static double[] NU_TABLE    = {17.46, 11.56, 7.37, 5.74, 4.86};

    @Override
    protected double Nu_laminar(){
        double alpha = getGeometry().alpha();
        // error check that alpha is within the supported range of the table (0.05 <= alpha < 1)
        if (alpha < 0.05 || alpha >= 1.0) return Double.NaN;

        for (int i = 0; i < ALPHA_TABLE.length - 1; i++) {
            if (alpha >= ALPHA_TABLE[i] && alpha <= ALPHA_TABLE[i + 1]) {      // find the two table entries that bracket alpha
                double alpha_1 = ALPHA_TABLE[i];
                double alpha_2 = ALPHA_TABLE[i + 1];
                double Nu_a1 = NU_TABLE[i];
                double Nu_a2 = NU_TABLE[i + 1];
                return Nu_a1 + (((alpha - alpha_1) / (alpha_2 - alpha_1)) * (Nu_a2 - Nu_a1));
                // also handles alpha exactly equal to a table value (if alpha = alpha_1, returns Nu_a1 + 0
                // if alpha = alpha_2, returns Nu_a1 + Nu_a2 - Nu_a1 which is just Nu_a2;
            }
        }
        return Double.NaN;      // if for some reason its never reached: the range check above guarantees alpha is bracketed, but Java requires a return
    }




    // turbulent equations

    // modified Reynolds number - equation 16
    private double Re_star(){
        double alpha = getGeometry().alpha();
        return getRe() * ((((1 + Math.pow(alpha, 2)) * Math.log(alpha)) + (1 - Math.pow(alpha, 2)))
                / (Math.pow((1 - alpha), 2) * Math.log(alpha))); }

    // friction factor for turbulent heat transfer - equation 17
    private double f_a(){
        return Math.pow(((1.8 * Math.log10(Re_star())) - 1.5), -2); }

    // correction term k1 - equation 18
    private double k1(){
        return 1.07 + (900 / getRe()) - (0.63 / (1 + 10 * getPr())); }

    // geometry correction factor - equation 19
    private double f_geom(){
        return 0.75 * Math.pow(getGeometry().alpha(), -0.17); }

    // length correction factor - equation 20
    private double f_length(){
        return 1 + Math.pow((d_h() / getGeometry().lStraightTotal()), 2.0 / 3.0); }

    // Nusselt number for turbulent flow - equation 21
    @Override
    protected double Nu_turbulent(){
        return f_geom() * f_length() * (((f_a() / 8) * getRe() * getPr()) / (k1() + (12.7 * (Math.pow(f_a() / 8, 0.5)) * (Math.pow(getPr(), 2.0 / 3.0) - 1)))); }




    // pressure drop equations

    // Darcy friction factor for laminar flow in an annulus - equation 42
    @Override
    protected double f_d_laminar(){
        double alpha = getGeometry().alpha();
        return (64 / getRe()) * Math.pow(1 - alpha, 2)
                / (1 + Math.pow(alpha, 2) + (1 - Math.pow(alpha, 2)) / Math.log(alpha)); }
}
