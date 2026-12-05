// counter-current flow arrangement: the streams enter at opposite ends of the exchanger
public class CounterCurrentExchanger extends HeatExchanger_Geometry {

    // constructor
    public CounterCurrentExchanger(int n, double l_Leg, double dInner_In, double dInner_Out, double dOuter_In) {
        super(n, l_Leg, dInner_In, dInner_Out, dOuter_In);
    }

    // copy constructor
    public CounterCurrentExchanger(CounterCurrentExchanger source) {
        super(source);
    }





    //========================================================================================================
    //                                    Overriden methods for specific child class
    //========================================================================================================

    @Override
    public HeatExchanger_Geometry clone() {
        return new CounterCurrentExchanger(this);
    }

    // equation 36: effectiveness for counter-current flow
    @Override
    public double effectiveness(double NTU, double C_r) {
        if (C_r == 1) return NTU / (1 + NTU);       // special case C_r = 1
        return (1 - Math.exp(-NTU * (1 - C_r))) / (1 - C_r * Math.exp(-NTU * (1 - C_r)));
    }

    // equation 41: each inlet is at the same end as the other stream's outlet
    @Override
    public double minApproach(double t_w_in, double t_w_out, double t_p_in, double t_p_out) {
        return Math.min(t_w_in - t_p_out, t_w_out - t_p_in);
    }
}
