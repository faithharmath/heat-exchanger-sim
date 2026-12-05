import java.text.DecimalFormat;

public class Main {
    public static void main(String[] args) {
        DecimalFormat df = new DecimalFormat("0.00");     // format decimals
        DecimalFormat df4 = new DecimalFormat("0.0000");  // format decimals
        DecimalFormat df_simple = new DecimalFormat("0"); // format decimals

        // Fixed design values from Deliverable 1 and 5...
        int nModules = 3;
        double lLeg = 6.0;              // meters
        double wallThickness = 0.0035;  // 3.5 mm in meters
        double dOuterIn = 0.102;        // meters (from base case / Deliverable 1)
        double targetTpOut = 55.0;      // desired process outlet temperature (deg C)
        double tolerance = 0.001;       // solver tolerance (deg C)
        int maxIterations = 100;

        // To track the best (lowest annual cost) feasible design found so far...
        boolean foundBest = false;
        double bestCost = 0.0;
        int bestDInnerInMm = 0;
        double bestDInnerOutMm = 0.0;
        String bestArrangement = "";
        String bestPlacement = "";
        double bestMw = 0.0;
        double bestTpOut = 0.0;
        double bestTwOut = 0.0;
        double bestDpInner = 0.0;
        double bestDpAnnulus = 0.0;

        // For the print at the end...
        int totalCount = 0;
        int feasibleCount = 0;
        int infeasibleCount = 0;
        System.out.println("===========================================================================================================================");
        System.out.println("d_in(mm) | d_out(mm) | Arrangement    | HW Location | Feasible | m_w (kg/s) | Cost ($/yr) | Status / Notes");
        System.out.println("===========================================================================================================================");

        // 1. Loop through inner pipe inside diameters: 30 mm to 90 mm in 5 mm steps (13 values)
        for (int dInMm = 30; dInMm <= 90; dInMm = dInMm + 5) {
            double dInnerIn = dInMm / 1000.0;
            double dInnerOut = dInnerIn + (2.0 * wallThickness);
            double dInnerOutMm = dInnerOut * 1000.0;

            // 2. Loop through flow arrangements: 0 = Countercurrent, 1 = Parallel (2 values)
            for (int flowChoice = 0; flowChoice < 2; flowChoice++) {
                String arrangementName;
                if (flowChoice == 0) {
                    arrangementName = "Countercurrent";
                } else {
                    arrangementName = "Parallel";
                }

                // 3. Loop through hot water placement: true = annulus, false = inner pipe (2 values)
                for (int placeChoice = 0; placeChoice < 2; placeChoice++) {
                    totalCount = totalCount + 1;

                    boolean hotWaterInAnnulus;
                    String placementName;
                    if (placeChoice == 0) {
                        hotWaterInAnnulus = true;
                        placementName = "Annulus";
                    } else {
                        hotWaterInAnnulus = false;
                        placementName = "Inner Pipe";
                    }

        // Define the fluid properties for both streams
        Fluid_Properties process = new Fluid_Properties(0.00164, 1040, 2.5, 25, 3600, 0.44,0.0002);
        Fluid_Properties hotWater = new Fluid_Properties(0.00038, 975, 2.0, 90, 4200, 0.66,0.0001 );

        HeatExchanger_Geometry exchangerGeom;
        if (flowChoice == 0) {
            exchangerGeom = new CounterCurrentExchanger(nModules, lLeg, dInnerIn, dInnerOut, dOuterIn);
        } else {
            exchangerGeom = new ParallelExchanger(nModules, lLeg, dInnerIn, dInnerOut, dOuterIn);
        }

        boolean isFeasible = false;
        String note = "";
        double solvedMw = 0.0;
        double annualCost = 0.0;
        double tpOut = 0.0;
        double twOut = 0.0;
        double dpInner = 0.0;
        double dpAnnulus = 0.0;

                    try {
                        NLE_Solver solver = new NLE_Solver(exchangerGeom, process, hotWater, hotWaterInAnnulus, targetTpOut, tolerance, maxIterations);
                        double[] mwResult = solver.calculateM_flow_required();

                        if (mwResult != null) {
                            solvedMw = mwResult[0];

                            Complete_Exchanger fullExchanger = new Complete_Exchanger(exchangerGeom, process, hotWater, hotWaterInAnnulus);
                            boolean updated = fullExchanger.setM_flow_hotWater(solvedMw);

                            if (updated) {
                                annualCost = fullExchanger.calculateC_annual();
                                tpOut = fullExchanger.getT_p_out();
                                twOut = fullExchanger.getT_w_out();
                                double[] delP = fullExchanger.calculate_P();
                                dpInner = delP[0];
                                dpAnnulus = delP[1];


                                boolean numbersAreValid = true;
                                if (Double.isNaN(annualCost) || Double.isInfinite(annualCost)) numbersAreValid = false;
                                if (Double.isNaN(tpOut) || Double.isInfinite(tpOut)) numbersAreValid = false;
                                if (Double.isNaN(twOut) || Double.isInfinite(twOut)) numbersAreValid = false;
                                if (Double.isNaN(dpInner) || Double.isInfinite(dpInner)) numbersAreValid = false;
                                if (Double.isNaN(dpAnnulus) || Double.isInfinite(dpAnnulus)) numbersAreValid = false;

                                if (numbersAreValid) {
                                    isFeasible = true;
                                    note = "Tp,out=" + df.format(tpOut) + "C, Tw,out=" + df.format(twOut) + "C";
                                } else {
                                    note = "Invalid number (NaN or Infinity)";
                                }
                            } else {
                                note = "Could not set solved mass flow";
                            }
                        } else {
                            note = "No root returned";
                        }
                    } catch (RootFinderException ex) {
                        note = "Infeasible (" + ex.getMessage() + ")";
                    } catch (IllegalArgumentException ex) {
                        note = "Infeasible (" + ex.getMessage() + ")";
                    }

                    if (isFeasible) {
                        feasibleCount = feasibleCount + 1;
                        System.out.println(
                                dInMm + "       | "
                                        + df.format(dInnerOutMm) + "     | "
                                        + arrangementName + " | "
                                        + placementName + "  | "
                                        + "YES      | "
                                        + df4.format(solvedMw) + "     | "
                                        + df.format(annualCost) + "     | "
                                        + note); //change spacing to align here

                        if (!foundBest || annualCost < bestCost) {
                            foundBest = true;
                            bestCost = annualCost;
                            bestDInnerInMm = dInMm;
                            bestDInnerOutMm = dInnerOutMm;
                            bestArrangement = arrangementName;
                            bestPlacement = placementName;
                            bestMw = solvedMw;
                            bestTpOut = tpOut;
                            bestTwOut = twOut;
                            bestDpInner = dpInner;
                            bestDpAnnulus = dpAnnulus;
                        }
                    } else {
                        infeasibleCount = infeasibleCount + 1;
                        System.out.println(
                                dInMm + "       | "
                                        + df.format(dInnerOutMm) + "     | "
                                        + arrangementName + " | "
                                        + placementName + "  | "
                                        + "NO       | "
                                        + "-          | "
                                        + "-           | "
                                        + note); //change spacing to align here
                    }
                }
            }
        }

        System.out.println("==========================================================================================================");
        System.out.println("Total designs tested: " + totalCount);
        System.out.println("Feasible designs:     " + feasibleCount);
        System.out.println("Infeasible designs:   " + infeasibleCount);
        System.out.println("==========================================================================================================");

        if (foundBest) {
            System.out.println("LOWEST-COST FEASIBLE DESIGN:");
            System.out.println("  Inner pipe inside diameter:  " + bestDInnerInMm + " mm");
            System.out.println("  Inner pipe outside diameter: " + df.format(bestDInnerOutMm) + " mm");
            System.out.println("  Flow arrangement:            " + bestArrangement);
            System.out.println("  Hot water placement:         " + bestPlacement);
            System.out.println("  Required hot water flow:     " + df4.format(bestMw) + " kg/s");
            System.out.println("  Total annual cost:           " + df.format(bestCost) + " CAD/yr");
            System.out.println("  Process outlet temp:         " + df.format(bestTpOut) + " deg C");
            System.out.println("  Hot water outlet temp:       " + df.format(bestTwOut) + " deg C");
            System.out.println("  Pressure drop (Inner):       " + df_simple.format(bestDpInner) + " Pa");
            System.out.println("  Pressure drop (Annulus):     " + df_simple.format(bestDpAnnulus) + " Pa");
        } else {
            System.out.println("No feasible design was found.");
        }
    }
}

//        FROM PREVIOUS DELIVERABLES:
//
//        // Heat Transfer rate
//        System.out.println("====================================================================");
//        System.out.println(" Base Case: The Heat Transfer Rate (q) is: " + df.format(baseCase.getQ()) + " (W)");
//
//        // Outlet temperatures for both streams
//        System.out.println("====================================================================");
//        System.out.println(" The outlet temperatures from the heat exchanger are: ");
//        System.out.println(" Process Stream: " + df.format(baseCase.getT_p_out()) + " (ºC)");
//        System.out.println(" Hot Water Stream: " + df.format(baseCase.getT_w_out()) + " (ºC)");
//
//        // Minimum approach temperature
//        System.out.println("====================================================================");
//        System.out.println(" The minimum approach temperature is: " + df.format(baseCase.getDt_min()) + " (ºC)");
//
//        // Calculate pressure drop
//        double[] del_P = baseCase.calculate_P();
//        System.out.println("====================================================================");
//        System.out.println("The total pressure drop across the heat exchanger is: ");
//        System.out.println("The Inner stream: " + df_simple.format(del_P[0]) + " (Pa)");
//        System.out.println("The Annular stream: " + df_simple.format(del_P[1]) + " (Pa)");
//
//        // Calculate the costs
//        double cost = baseCase.calculateC_annual();
//        System.out.println("====================================================================");
//        System.out.println(" Base Case: total annual cost is: " + df.format(cost) + " ($ CAD)");
//
//        // ========================================================================================
//        // refactor to take complete exchanger as an input instead of 4 information thingies
//        // ========================================================================================
//        // create NLE_solver object with our baseCase exchanger
//        NLE_Solver targetProcessTemp = new NLE_Solver(exchanger1,process,hotWater,hotWaterInAnnulus,45,0.001,100 );
//
//        // find the required mass flow rate to acheive the outlet temperature
//        double[] M_flow_required = new double[2];
//        M_flow_required = targetProcessTemp.calculateM_flow_required();
//        if (M_flow_required == null){
//            System.out.println("====================================================================");
//            System.out.println(" A hot water mass flow rate could not be found within the bounds to ");
//            System.out.println(" satisfy the process stream outlet temperature of " + df_simple.format(targetProcessTemp.getT_out_desired()) + "ºC.");
//        }
//        else {
//            System.out.println("====================================================================");
//            System.out.println(" The mass flow rate of hot water required to achieve a process ");
//            System.out.println(" stream outlet temperature of " + df_simple.format(targetProcessTemp.getT_out_desired()) +"ºC is: " + df.format(M_flow_required[0]) + " +/- " + df.format(M_flow_required[1]) + " (kg/s)");
//        }
