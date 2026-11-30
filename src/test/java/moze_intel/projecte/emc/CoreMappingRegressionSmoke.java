package moze_intel.projecte.emc;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.math.BigInteger;
import java.util.List;
import moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic;
import moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector;
import moze_intel.projecte.emc.arithmetic.FullBigFractionArithmetic;
import moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic;
import moze_intel.projecte.emc.collector.LongToBigFractionCollector;
import moze_intel.projecte.emc.generator.BigFractionToLongGenerator;
import org.apache.commons.math3.fraction.BigFraction;

/**
 * Standalone regression checks for the EMC graph solver and arithmetic core.
 * Run with the runPort26CoreRegression Gradle task from port26-core-regression.init.gradle.
 */
public final class CoreMappingRegressionSmoke {

    private CoreMappingRegressionSmoke() {
    }

    public static void main(String[] args) {
        checkRecipeInputAndOutputCounts();
        checkCheapestAlternativeAndDependency();
        checkUnseededAndSeededCycles();
        checkOverflowIsRejected();
        checkUnreachableNodesRemainWithoutEmc();
        checkFullArithmeticDenominatorOverflow();
        System.out.println("Core EMC mapping regression checks passed.");
    }

    private static void checkRecipeInputAndOutputCounts() {
        Harness harness = new Harness();
        harness.collector.setValueBefore("ore", 10L);
        harness.collector.addConversion(2, "plate", List.of("ore", "ore", "ore"));
        harness.collector.addConversion(4, "component", List.of("plate", "plate"));

        Object2LongMap<String> values = harness.generator.generateValues();
        equal(10, values.getLong("ore"), "seed value");
        equal(15, values.getLong("plate"), "3 input ore -> 2 plates");
        equal(7, values.getLong("component"), "2 plates -> 4 components, truncated");
    }

    private static void checkCheapestAlternativeAndDependency() {
        Harness harness = new Harness();
        harness.collector.setValueBefore("costly", 8L);
        harness.collector.setValueBefore("cheap", 5L);
        harness.collector.addConversion(2, "choice", List.of("costly", "costly"));
        harness.collector.addConversion(3, "choice", List.of("cheap", "cheap", "cheap"));
        harness.collector.addConversion(1, "dependent", List.of("choice", "choice"));

        Object2LongMap<String> values = harness.generator.generateValues();
        equal(5, values.getLong("choice"), "minimum of alternatives 16/2 and 15/3");
        equal(10, values.getLong("dependent"), "downstream conversion uses selected value");
    }

    private static void checkUnseededAndSeededCycles() {
        Harness harness = new Harness();
        harness.collector.addConversion(1, "unseeded-a", List.of("unseeded-b"));
        harness.collector.addConversion(1, "unseeded-b", List.of("unseeded-a"));
        harness.collector.setValueBefore("seed", 4L);
        harness.collector.addConversion(1, "seeded-a", List.of("seed"));
        harness.collector.addConversion(1, "seeded-b", List.of("seeded-a"));
        harness.collector.addConversion(1, "seeded-a", List.of("seeded-b"));

        Object2LongMap<String> values = harness.generator.generateValues();
        equal(0, values.getLong("unseeded-a"), "unseeded cycle has no value");
        equal(0, values.getLong("unseeded-b"), "unseeded cycle has no value");
        equal(4, values.getLong("seeded-a"), "seed propagates into cycle");
        equal(4, values.getLong("seeded-b"), "seed propagates through cycle");
    }

    private static void checkOverflowIsRejected() {
        Harness harness = new Harness();
        long large = Long.MAX_VALUE / 2 + 1;
        harness.collector.setValueBefore("large-a", large);
        harness.collector.setValueBefore("large-b", large);
        harness.collector.addConversion(1, "overflow-result", List.of("large-a", "large-b"));

        Object2LongMap<String> values = harness.generator.generateValues();
        equal(large, values.getLong("large-a"), "large seed a");
        equal(large, values.getLong("large-b"), "large seed b");
        equal(0, values.getLong("overflow-result"), "overflowing recipe is not assigned EMC");
    }

    private static void checkUnreachableNodesRemainWithoutEmc() {
        Harness harness = new Harness();
        harness.collector.setValueBefore("known", 2L);
        harness.collector.addConversion(1, "blocked", List.of("known", "missing"));
        harness.collector.addConversion(1, "downstream", List.of("blocked"));

        Object2LongMap<String> values = harness.generator.generateValues();
        equal(2, values.getLong("known"), "known ingredient");
        equal(0, values.getLong("missing"), "unknown ingredient remains unvalued");
        equal(0, values.getLong("blocked"), "recipe with unknown ingredient is unresolved");
        equal(0, values.getLong("downstream"), "unresolved value does not propagate");
    }

    private static void checkFullArithmeticDenominatorOverflow() {
        FullBigFractionArithmetic arithmetic = new FullBigFractionArithmetic();
        BigFraction tiny = new BigFraction(BigInteger.ONE, BigInteger.valueOf(Long.MAX_VALUE));
        BigFraction divided = arithmetic.div(tiny, Long.MAX_VALUE);
        if (!arithmetic.isZero(divided)) {
            throw new AssertionError("full fraction arithmetic must reject a denominator above Long.MAX_VALUE; got " + divided);
        }
    }

    private static void equal(long expected, long actual, String description) {
        if (expected != actual) {
            throw new AssertionError(description + ": expected " + expected + ", got " + actual);
        }
    }

    private static final class Harness {

        private final SimpleGraphMapper<String, BigFraction, IValueArithmetic<BigFraction>> mapper =
                new SimpleGraphMapper<>(new HiddenBigFractionArithmetic());
        private final BigFractionToLongGenerator<String> generator = new BigFractionToLongGenerator<>(mapper);
        private final IExtendedMappingCollector<String, Long, IValueArithmetic<BigFraction>> collector =
                new LongToBigFractionCollector<>(mapper);
    }
}
