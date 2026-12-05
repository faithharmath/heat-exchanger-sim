// parallel flow arrangement: both streams enter at the same end of the exchanger
public class ParallelExchanger extends HeatExchanger_Geometry {

    // constructor
    public ParallelExchanger(int n, double l_Leg, double dInner_In, double dInner_Out, double dOuter_In) {
        super(n, l_Leg, dInner_In, dInner_Out, dOuter_In);
    }

    // copy constructor
    public ParallelExchanger(ParallelExchanger source) {
        super(source);
    }







    //========================================================================================================
    //                                    Overriden methods for specific child class
    //========================================================================================================

    @Override
    public HeatExchanger_Geometry clone() {
        return new ParallelExchanger(this);
    }

    // equation 35: effectiveness for parallel flow
    @Override
    public double effectiveness(double NTU, double C_r) {
        return (1 - Math.exp(-NTU * (1 + C_r))) / (1 + C_r);
    }

    // equation 40: inlets are at the same end, outlets at the other end
    @Override
    public double minApproach(double t_w_in, double t_w_out, double t_p_in, double t_p_out) {
        return Math.min(t_w_in - t_p_in, t_w_out - t_p_out);
    }
}
