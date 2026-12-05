public class RootFinderException extends RuntimeException
{
    private final boolean iterationLimitReached;

    public RootFinderException(String message, boolean iterationLimitReached)
    {
        super(message);
        this.iterationLimitReached = iterationLimitReached;
    }

    public RootFinderException(String message)
    {
        this(message, false);
    }

    public boolean isIterationLimitReached()
    {
        return iterationLimitReached;
    }

    public boolean equals(Object comparator)
    {
        if (comparator == null || this.getClass() != comparator.getClass()) return false;

        RootFinderException obj = (RootFinderException) comparator;
        if (this.iterationLimitReached != obj.iterationLimitReached) return false;

        String message = getMessage();
        if (message == null) return obj.getMessage() == null;

        return message.equals(obj.getMessage());
    }
}
