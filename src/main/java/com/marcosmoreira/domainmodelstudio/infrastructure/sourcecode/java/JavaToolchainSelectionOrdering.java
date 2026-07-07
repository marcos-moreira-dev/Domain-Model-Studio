package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Orden estable de backends Java, separado del probe/selección de capacidades. */
final class JavaToolchainSelectionOrdering {
    private JavaToolchainSelectionOrdering() {}

    static Comparator<JavaToolchainParserBackendCapabilities.JavaToolchainSelection> comparator(
            JavaToolchainRequirement requirement) {
        Comparator<JavaToolchainParserBackendCapabilities.JavaToolchainSelection> comparator = Comparator
                .comparingInt((JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection) ->
                        selection.capability().level().priority())
                .thenComparing(selection -> selection.capability().syntaxVersionEnforced());

        if (requirement != null && requirement.mavenSelectPolicy()) {
            if (requirement.preferCurrentRuntimeWhenMatching()) {
                comparator = comparator.thenComparing(JavaToolchainSelectionOrdering::isCurrentRuntime);
            }
            for (String criterion : requirement.selectionComparators()) {
                comparator = switch (criterion) {
                    case "lts" -> comparator.thenComparing(
                            selection -> selection.toolchain() != null && selection.toolchain().lts());
                    case "current" -> comparator.thenComparing(JavaToolchainSelectionOrdering::isCurrentRuntime);
                    case "env" -> comparator.thenComparing(JavaToolchainSelectionOrdering::hasEnvironmentEvidence);
                    case "version" -> comparator.thenComparing(
                            JavaToolchainSelectionOrdering::observedVersion,
                            JavaToolchainSelectionOrdering::compareNumericVersions);
                    case "vendor" -> comparator.thenComparing(
                            JavaToolchainSelectionOrdering::vendorSortKey, Comparator.reverseOrder());
                    default -> comparator;
                };
            }
            return comparator.thenComparing(JavaToolchainSelectionOrdering::stableToolchainKey,
                    Comparator.reverseOrder());
        }

        return comparator
                .thenComparing(JavaToolchainSelectionOrdering::isCurrentRuntime)
                .thenComparingInt(selection -> selection.toolchain() == null
                        ? 0 : selection.toolchain().featureVersion())
                .thenComparing(JavaToolchainSelectionOrdering::stableToolchainKey, Comparator.reverseOrder());
    }

    private static boolean isCurrentRuntime(
            JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection) {
        return selection.toolchain() != null && selection.toolchain().currentRuntime();
    }

    private static boolean hasEnvironmentEvidence(
            JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection) {
        return selection.toolchain() != null && !selection.toolchain().environmentNames().isEmpty();
    }

    private static String observedVersion(
            JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection) {
        if (selection.toolchain() == null) return "0";
        return selection.toolchain().observedToken("version")
                .orElse(Integer.toString(selection.toolchain().featureVersion()));
    }

    private static int compareNumericVersions(String left, String right) {
        List<Integer> leftNumbers = numericVersionParts(left);
        List<Integer> rightNumbers = numericVersionParts(right);
        int size = Math.max(leftNumbers.size(), rightNumbers.size());
        for (int i = 0; i < size; i++) {
            int l = i < leftNumbers.size() ? leftNumbers.get(i) : 0;
            int r = i < rightNumbers.size() ? rightNumbers.get(i) : 0;
            int comparison = Integer.compare(l, r);
            if (comparison != 0) return comparison;
        }
        return String.valueOf(left).compareToIgnoreCase(String.valueOf(right));
    }

    private static List<Integer> numericVersionParts(String value) {
        List<Integer> result = new ArrayList<>();
        var matcher = java.util.regex.Pattern.compile("\\d+").matcher(value == null ? "" : value);
        while (matcher.find() && result.size() < 8) {
            try {
                result.add(Integer.parseInt(matcher.group()));
            } catch (NumberFormatException ignored) {
                result.add(Integer.MAX_VALUE);
            }
        }
        return List.copyOf(result);
    }

    private static String vendorSortKey(
            JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection) {
        if (selection.toolchain() == null) return "~";
        return selection.toolchain().observedToken("vendor")
                .orElse(selection.toolchain().vendor())
                .strip()
                .toLowerCase(Locale.ROOT);
    }

    private static String stableToolchainKey(
            JavaToolchainParserBackendCapabilities.JavaToolchainSelection selection) {
        return selection.toolchain() == null ? "~" : selection.toolchain().id();
    }
}
