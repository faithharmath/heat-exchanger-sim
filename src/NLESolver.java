public final class NLESolver
{
    public static double solve(NLEFunction function, double startBound, double endBound, double searchIncrement, double tolerance, int maxIterations)
    {
        if (function == null) throw new IllegalArgumentException("Function is required.");
        boolean ascending = startBound < endBound;
        if (searchIncrement == 0.0) throw new IllegalArgumentException("Search increment must be nonzero.");
        if (startBound < endBound && searchIncrement < 0.0) throw new IllegalArgumentException("Search increment must be positive for ascending bounds.");
        if (startBound > endBound && searchIncrement > 0.0) throw new IllegalArgumentException("Search increment must be negative for descending bounds.");
        if (tolerance <= 0.0) throw new IllegalArgumentException("Residual tolerance must be positive.");
        if (maxIterations < 1) throw new IllegalArgumentException("At least one Ridders iteration is required.");

        double current = startBound;
        double currentResidual = function.evaluate(current);
        if (Math.abs(currentResidual) <= tolerance) return current;

        while ((ascending && current < endBound) || (!ascending && current > endBound))
        {
            double next = current + searchIncrement;

            if (ascending) next = Math.min(next, endBound);
            else next = Math.max(next, endBound);

            if (next == current) throw new IllegalArgumentException("Search increment is too small to advance from x = " + current + ".");

            double nextResidual = function.evaluate(next);
            if (Math.abs(nextResidual) <= tolerance) return next;
            if (currentResidual * nextResidual < 0.0)
            {
                if (ascending) return riddersMethod(function, current, currentResidual, next, nextResidual, tolerance, maxIterations);
                return riddersMethod(function, next, nextResidual, current, currentResidual, tolerance, maxIterations);
            }

            current = next;
            currentResidual = nextResidual;
        }

        throw new RootFinderException("No root was bracketed between " + startBound + " and " + endBound + ".");
    }

    private static double riddersMethod(NLEFunction function, double left, double leftResidual, double right, double rightResidual, double tolerance, int maxIterations)
    {
        for (int i = 0; i < maxIterations; i++)
        {
            double midpoint = left + (right - left) / 2.0;
            double midpointResidual = function.evaluate(midpoint);
            if (Math.abs(midpointResidual) <= tolerance) return midpoint;

            double denominator = Math.sqrt(midpointResidual * midpointResidual - leftResidual * rightResidual);
            double correction = (midpoint - left) * (midpointResidual / denominator);
            if (leftResidual < 0.0) correction = -correction;
            double trial = midpoint + correction;

            if (!(trial > left && trial < right)) trial = midpoint;
            double trialResidual;
            if (trial == midpoint) trialResidual = midpointResidual;
            else trialResidual = function.evaluate(trial);
            if (Math.abs(trialResidual) <= tolerance) return trial;

            if (midpointResidual * trialResidual < 0.0)
            {
                if (midpoint < trial)
                {
                    left = midpoint;
                    leftResidual = midpointResidual;
                    right = trial;
                    rightResidual = trialResidual;
                }
                else
                {
                    left = trial;
                    leftResidual = trialResidual;
                    right = midpoint;
                    rightResidual = midpointResidual;
                }
            }
            else if (leftResidual * trialResidual < 0.0)
            {
                right = trial;
                rightResidual = trialResidual;
            }
            else
            {
                left = trial;
                leftResidual = trialResidual;
            }
        }

        throw new RootFinderException("Ridders' method did not meet the residual tolerance within " + maxIterations + " iterations.", true);
    }
}
