public class NLE_Solver {
    private HeatExchanger_Geometry geometry;
    private Fluid_Properties process;
    private Fluid_Properties hotWater;
    private boolean hotWaterInAnnulus;
    private Complete_Exchanger exchanger;                                                                // true -> process is inner, hot water is annular
    private double T_out_desired;
    private double tolerance;                                                                           // absolute residual, deg C
    private int maxIterations;                                                                          // int
    private double M_FLOW_MAX = 8;                                                                      // kg/s hotWater
    private double M_FLOW_MIN = 0.5;                                                                    // kg/s hotWater

    // constructor
    public NLE_Solver (HeatExchanger_Geometry geometry, Fluid_Properties process, Fluid_Properties hotWater, boolean hotWaterInAnnulus, double T_out_desired, double tolerance, int maxIterations) {
        if (geometry == null || process == null || hotWater == null) System.exit(0);
        this.geometry = geometry.clone();
        this.process = new Fluid_Properties(process);
        this.hotWater = new Fluid_Properties(hotWater);
        this.hotWaterInAnnulus = hotWaterInAnnulus;
        this.exchanger = new Complete_Exchanger(geometry, process, hotWater, hotWaterInAnnulus);
        this.T_out_desired = T_out_desired;
        this.tolerance = tolerance;
        this.maxIterations = maxIterations;
    }

    // copy constructor
    public NLE_Solver (NLE_Solver source){
        if (source == null) System.exit(0);
        this.geometry = source.geometry.clone();
        this.process = new Fluid_Properties(source.process);
        this.hotWater = new Fluid_Properties(source.hotWater);
        this.hotWaterInAnnulus = source.hotWaterInAnnulus;
        this.exchanger = new Complete_Exchanger(source.exchanger);
        this.T_out_desired = source.T_out_desired;
        this.tolerance = source.tolerance;
        this.maxIterations = source.maxIterations;
    }

    // getter methods
    public double getT_out_desired(){ return this.T_out_desired; }

        //========================================================================================================
        //                                    NLE Solver Calculations
        //========================================================================================================

    // calculates the new outlet temperature of the process stream for a given mass flow rate of hotWater
    // this uses the code from part 1 to calculate the process outlet temperature so we complete that requirement
    private double calculate_T_outProcess(double M_flow_hotWater) {
        if (M_flow_hotWater > M_FLOW_MAX || M_flow_hotWater < M_FLOW_MIN) {
            throw new IllegalArgumentException("Hot water flow rate out of bounds (0.5-8.0 kg/s): " + M_flow_hotWater);
        }
        boolean ok = this.exchanger.setM_flow_hotWater(M_flow_hotWater);
        if (!ok) {
            throw new IllegalArgumentException("Failed to update hot water mass flow rate: " + M_flow_hotWater);
        }
        return this.exchanger.getT_p_out();
    }

    // helper method for finding roots
    private double f_x(double M_flow_i){
        return this.T_out_desired - calculate_T_outProcess(M_flow_i);
    }
// Updated to use Deliverable 5 files:
    public double[] calculateM_flow_required(){
        NLEFunction function = (double mDotW) -> f_x(mDotW);
        double searchIncrement = (M_FLOW_MAX - M_FLOW_MIN) / 40.0;
        double root = NLESolver.solve(function, M_FLOW_MIN, M_FLOW_MAX, searchIncrement, this.tolerance, this.maxIterations);
        return new double[]{ root, this.tolerance };
    }

    // FROM BEFORE DELIVERABLE 5:

//    private double[] incremental_search (int n_intervals){
//        double stepSize = (M_FLOW_MAX-M_FLOW_MIN)/n_intervals;
//        // incremental search loop
//        double x_lower = M_FLOW_MIN;
//        double f_lower = f_x(x_lower);
//        double x_upper = M_FLOW_MAX;
//        double f_upper = f_x(x_upper);
//        // if there is no sign change over the entire interval, then we can cancel incremental search because we will never find a sign change in smaller steps
//        if ( f_lower * f_upper > 0) System.exit(0);
//        // if the code gets to this point, that means a sign change HAS to exist within the search interval
//        // check the upper and lower bounds if they are exactly the root
//        if (f_lower == 0) return new double[] { x_lower, x_lower };                                     // the lower bound of the search range is exactly the root
//        if (f_upper == 0) return new double[] {x_upper, x_upper};                                       // the upper bound of the search range is exactly the root
//        // incrementally step through the search interval
//        for (int i = 0; i < n_intervals; i++) {
//            x_upper = M_FLOW_MIN + (i + 1) * stepSize;
//            f_upper = f_x(x_upper);
//            if (f_upper == 0) return new double[] { x_upper, x_upper };                                 // an intermediate search point is exactly the root
//            if (f_lower * f_upper < 0){                                                                // this version also doesn't create an extra array beforehand, it just returns the two values
//                return new double[] { x_lower, x_upper };
//            }
//            x_lower = x_upper;
//            f_lower = f_upper;
//        } return null; }
//
//    // add a third pos in the array to return i and do 100-i for the Max number of iterations
//    // Ridders' method to narrow in on the root until we are below the tolerance
//    private double[] findM_flow(double[] root_interval){
//        int i = 0;
//        double xa = root_interval[0];                                                                   // initial lower bound of mass flow rate
//        double xb = root_interval[1];                                                                   // initial upper bound of mass flow rate
//        while (i<maxIterations){
//            double x1 = (xa + xb) / 2;
//            double fxa = f_x(xa);
//            double fxb = f_x(xb);
//            double fx1 = f_x(x1);
//            // find midpoint (x1),  then use ridders to guess x3
//            double x3 = x1 + ((x1 - xa)*(((Math.signum(fxa-fxb))*fx1)/(Math.sqrt((fx1 * fx1)-(fxa*fxb)))));
//            double fx3 = f_x(x3);
//            // calculate and store all values for the entire iteration
//
//            // check if we found the root
//            if ( Math.abs(fx3) <= tolerance){                                                       // exit condition when absolute residual error <= tolerance
//                return new double[]{x3, Math.max(x3 - xa, xb - x3)}; }                                  // return the M_flow and the +/- error (pessimistic approach, max distance from x3 to either bound - often overstates the error as larger than it really is but this is the safest approach)
//
//            // if we did not find root, apply ridders method again
//            if (x3 > x1){                                                                               // [xa , x1 , x3 , xb]
//                if (fxa * fx1 < 0)
//                    xb = x1;
//                else if (fx1 * fx3<0){
//                    xa = x1; xb = x3;}
//                else xa = x3; }
//            else if ( x3 == x1 ) {                                                                      // weird case where x3 is rounded to be the same as the midpoint because its stored as a double
//                if (fxa * fx1 < 0)                                                                      // [xa , (x3=x1), xb]
//                    xb = x1;
//                else xa = x3; }
//            else {                                                                                      // [xa , x3 , x1 , xb]
//                if (fxa * fx3 < 0)
//                    xb = x3;
//                else if (fx3 * fx1 <0){
//                    xa = x3; xb = x1;}
//                else xa = x1; }
//
//            // update the iteration and try again
//            i++; }
//        return null; }                                                                                  // hopefully we do not get to this point, means we went over maxIterations
//
//    public double[] calculateM_flow_required(){
//        double[] bracket = incremental_search(10);
//        if (bracket == null) return null;                                                               // no root found from incremental search in 0.5–8 kg/s
//        if (bracket[0] == bracket[1]) return new double[]{bracket[0], 0};                               // incremental search landed exactly on the root, so Ridders is not needed (it would divide by zero)
//        return findM_flow(bracket); }                                                                   // return the M_flow_hotWater in [0] and the error in [1], returns null if no root found in ridders method
//
}