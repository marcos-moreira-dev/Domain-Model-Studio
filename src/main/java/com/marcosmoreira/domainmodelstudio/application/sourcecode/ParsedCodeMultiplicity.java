package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/** Multiplicidad neutral para relaciones UML derivadas desde campos, colecciones o frameworks. */
public record ParsedCodeMultiplicity(
        String lowerBound,
        String upperBound,
        String label
) {
    private static final ParsedCodeMultiplicity UNKNOWN = new ParsedCodeMultiplicity("", "", "");
    private static final ParsedCodeMultiplicity ONE = new ParsedCodeMultiplicity("1", "1", "1");
    private static final ParsedCodeMultiplicity MANY = new ParsedCodeMultiplicity("0", "*", "0..*");

    public ParsedCodeMultiplicity {
        lowerBound = normalize(lowerBound);
        upperBound = normalize(upperBound);
        label = normalize(label);
        if (label.isBlank() && !lowerBound.isBlank() && !upperBound.isBlank()) {
            label = lowerBound.equals(upperBound) ? lowerBound : lowerBound + ".." + upperBound;
        }
    }

    public static ParsedCodeMultiplicity unknown() {
        return UNKNOWN;
    }

    public static ParsedCodeMultiplicity one() {
        return ONE;
    }

    public static ParsedCodeMultiplicity many() {
        return MANY;
    }

    public boolean isKnown() {
        return !label.isBlank() || !lowerBound.isBlank() || !upperBound.isBlank();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
