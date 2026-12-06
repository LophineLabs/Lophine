package carpet.script.external;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Lophine - Scarpet's Fabric-style version conditions without a loader dependency.
 * In particular, caret means the same major even for 0.x, and tilde the same minor.
 * Semantics follow Fabric Loader's VersionPredicateParser/VersionComparisonOperator.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class ScarpetVersionPredicate
{
    private ScarpetVersionPredicate() {}

    public static boolean isSemantic(String version)
    {
        return parseActualVersion(version).components != null;
    }

    public static Predicate<String> parse(String condition)
    {
        List<Predicate<ParsedVersion>> terms = new ArrayList<>();
        for (String token : condition.split(" "))
        {
            token = token.trim();
            if (token.isEmpty() || token.equals("*")) continue;
            String operator = "=";
            for (String candidate : List.of(">=", "<=", ">", "<", "=", "~", "^"))
            {
                if (token.startsWith(candidate))
                {
                    operator = candidate;
                    token = token.substring(candidate.length());
                    break;
                }
            }
            ParsedVersion reference = parseVersion(token, true);
            if (reference.components == null)
            {
                if (operator.equals(">") || operator.equals("<"))
                    throw new IllegalArgumentException("Exclusive bounds require a semantic version: " + token);
                operator = "=";
            }
            else if (reference.components[reference.components.length - 1] == -1)
            {
                if (!operator.equals("="))
                    throw new IllegalArgumentException("Wildcard versions require equality: " + token);
                int[] prefix = Arrays.copyOf(reference.components, reference.components.length - 1);
                if (prefix[0] == -1) throw new IllegalArgumentException("Wildcard range requires a numeric prefix: " + token);
                String lower = Arrays.stream(prefix).mapToObj(Integer::toString).collect(java.util.stream.Collectors.joining("."))
                        + "-" + (token.indexOf('+') < 0 ? "" : token.substring(token.indexOf('+')));
                reference = new ParsedVersion(lower, prefix, "");
                if (prefix.length <= 2)
                {
                    operator = prefix.length == 1 ? "^" : "~";
                }
                else
                {
                    terms.add(term(">=", reference));
                    int[] upper = prefix.clone();
                    upper[upper.length - 1]++;
                    reference = new ParsedVersion(token, upper, "");
                    operator = "<";
                }
            }
            terms.add(term(operator, reference));
        }
        return version -> {
            ParsedVersion present = parseActualVersion(version);
            return terms.stream().allMatch(term -> term.test(present));
        };
    }

    private static Predicate<ParsedVersion> term(String operator, ParsedVersion reference)
    {
        return present -> {
            if (present.components == null || reference.components == null)
                return !operator.equals(">") && !operator.equals("<") && present.friendly.equals(reference.friendly);
            int comparison = present.compareTo(reference);
            return switch (operator)
            {
                case ">=" -> comparison >= 0;
                case "<=" -> comparison <= 0;
                case ">" -> comparison > 0;
                case "<" -> comparison < 0;
                case "^" -> comparison >= 0 && present.component(0) == reference.component(0);
                case "~" -> comparison >= 0 && present.component(0) == reference.component(0) && present.component(1) == reference.component(1);
                default -> comparison == 0;
            };
        };
    }

    private static ParsedVersion parseActualVersion(String value)
    {
        // Lophine - Bukkit permits an empty plugin version; it still represents an installed component.
        return value.isEmpty() ? new ParsedVersion(value, null, null) : parseVersion(value, false);
    }

    private static ParsedVersion parseVersion(String value, boolean allowWildcard)
    {
        if (value.isEmpty()) throw new IllegalArgumentException("Version must be a non-empty string");
        String core = value;
        int plus = core.indexOf('+');
        String build = plus < 0 ? "" : core.substring(plus);
        if (plus >= 0) core = core.substring(0, plus);
        int dash = core.indexOf('-');
        String prerelease = dash < 0 ? null : core.substring(dash + 1);
        if (dash >= 0) core = core.substring(0, dash);
        if (core.isEmpty() || core.startsWith(".") || core.endsWith(".")
                || (prerelease != null && !prerelease.matches("|[-0-9A-Za-z]+(\\.[-0-9A-Za-z]+)*")))
            return new ParsedVersion(value, null, null);
        String[] parts = core.split("\\.");
        int[] components = new int[parts.length];
        int wildcard = -1;
        for (int i = 0; i < parts.length; i++)
        {
            if (allowWildcard && (parts[i].equals("x") || parts[i].equals("X") || parts[i].equals("*")))
            {
                if (prerelease != null || parts.length == 1) return new ParsedVersion(value, null, null);
                if (wildcard < 0) wildcard = i;
                components[i] = -1;
            }
            else
            {
                if (wildcard >= 0) return new ParsedVersion(value, null, null);
                try
                {
                    components[i] = Integer.parseInt(parts[i]);
                }
                catch (NumberFormatException e)
                {
                    // Non-semantic plugin versions still support exact string requirements.
                    return new ParsedVersion(value, null, null);
                }
                if (components[i] < 0) return new ParsedVersion(value, null, null);
            }
        }
        if (wildcard > 0) components = Arrays.copyOf(components, wildcard + 1);
        String friendly = Arrays.stream(components).mapToObj(component -> component == -1 ? "x" : Integer.toString(component))
                .collect(java.util.stream.Collectors.joining("."));
        return new ParsedVersion(friendly + (prerelease == null ? "" : "-" + prerelease) + build, components, prerelease);
    }

    @ExtendModule(module = "carpet", part = "carpet")
    private record ParsedVersion(String friendly, int[] components, String prerelease)
    {
        int component(int index)
        {
            return index < components.length ? components[index] : 0;
        }

        int compareTo(ParsedVersion other)
        {
            for (int i = 0; i < Math.max(components.length, other.components.length); i++)
            {
                int comparison = Integer.compare(component(i), other.component(i));
                if (comparison != 0) return comparison;
            }
            if (prerelease == null) return other.prerelease == null ? 0 : 1;
            if (other.prerelease == null) return -1;
            String[] left = prerelease.isEmpty() ? new String[0] : prerelease.split("\\.");
            String[] right = other.prerelease.isEmpty() ? new String[0] : other.prerelease.split("\\.");
            for (int i = 0; i < Math.min(left.length, right.length); i++)
            {
                boolean leftNumeric = left[i].matches("0|[1-9][0-9]*");
                boolean rightNumeric = right[i].matches("0|[1-9][0-9]*");
                if (leftNumeric != rightNumeric) return leftNumeric ? -1 : 1;
                if (leftNumeric)
                {
                    int lengthComparison = Integer.compare(left[i].length(), right[i].length());
                    if (lengthComparison != 0) return lengthComparison;
                }
                int comparison = left[i].compareTo(right[i]);
                if (comparison != 0) return comparison;
            }
            return Integer.compare(left.length, right.length);
        }
    }
}
