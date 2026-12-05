// the inner pipe passage: the fluid flows inside the inner pipe
public class InnerPipe extends Passage {

    // constructor
    public InnerPipe(Fluid_Properties fluid, HeatExchanger_Geometry geometry){
        super(fluid, geometry);
    }

    // copy constructor
    public InnerPipe(InnerPipe source){
        super(source);
    }

    @Override
    public Passage clone(){ return new InnerPipe(this); }



    //========================================================================================================
    //                                     Inner Pipe Geometry
    //========================================================================================================

    // inner pipe flow area (m^2) - equation 2
    @Override
    protected double area(){
        return (Math.PI/4 * Math.pow(getGeometry().getdInner_In(), 2));
    }

    // hydraulic diameter is the inside diameter of the inner pipe (m) - as stated under equation 7
    @Override
    protected double d_h(){
        return getGeometry().getdInner_In();
    }

    // inner side resistances are referenced to the outside area: d_inner,out / d_inner,in (equations 23, 24)
    @Override
    protected double areaRatio(){
        return getGeometry().getdInner_Out() / getGeometry().getdInner_In();
    }



    //========================================================================================================
    //                                     Equations for Inner Pipe
    //========================================================================================================

    // laminar equations

    // Graetz number for laminar flow - equation 9
    private double Gz(){
        return (getRe() * getPr() * d_h()) / getGeometry().lStraightTotal();
    }

    // Nusselt number for laminar flow - equation 10
    @Override
    protected double Nu_laminar(){
        return 3.66 + (0.0668 * Gz()) / (1 + (0.04 * Math.pow(Gz(), 2.0 / 3.0))); }




    // turbulent equations

    // smooth pipe friction factor for turbulent heat transfer - equation 11
    private double f_0(){
        return Math.pow((-1.8 * Math.log10(6.9 / getRe())), -2); }

    // Nusselt number for turbulent flow - equation 12
    @Override
    protected double Nu_turbulent(){
        double f_0 = f_0();
        double Re = getRe();
        double Pr = getPr();
        return ((f_0 / 8) * (Re - 1000) * Pr) / (1 + 12.7 * (Math.pow((f_0 / 8), 0.5)) * (Math.pow(Pr, 2.0 / 3.0) - 1)); }



    // pressure drop equations

    // Darcy friction factor for laminar flow in a pipe - equation 42
    @Override
    protected double f_d_laminar(){
        return 64 / getRe();
    }


}
