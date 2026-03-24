package dojo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.SpelCompilerMode;
import org.springframework.expression.spel.SpelParserConfiguration;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.DataBindingPropertyAccessor;
import org.springframework.expression.spel.support.StandardEvaluationContext;

public class SpelEvaluator {
    private static final Logger log = LoggerFactory.getLogger(SpelEvaluator.class);

    private final EvaluationContext evaluationContext;
    private final SpelExpressionParser parser;
    private final Map<String, Expression> expressionsCache = new ConcurrentHashMap<>();

    private static final Map<String, Object> variables = Map.of(
            "a", 4L,
            "b", "#squareRoot(a)",
            "c", "#getFor(a, 'bEntity')"
    );

    private final Map<String, Object> resolvedVariables;

    public SpelEvaluator() {
        StandardEvaluationContext stdEvaluationContext = new StandardEvaluationContext();
        stdEvaluationContext.setPropertyAccessors(List.of(
                new MapAccessor(),
                DataBindingPropertyAccessor.forReadOnlyAccess())
        );

        try {
            stdEvaluationContext.registerFunction("number", this.getClass().getMethod("parseToNumber", String.class));
            stdEvaluationContext.registerFunction("squareRoot", this.getClass().getMethod("squareRoot", String.class));
            stdEvaluationContext.registerFunction("pow", this.getClass().getMethod("pow", String.class, String.class));
            stdEvaluationContext.registerFunction("getFor", this.getClass().getMethod("getFor", BigDecimal.class, String.class));
        } catch (NoSuchMethodException e) {
            log.error("Error registering functions", e);
        }

        SpelParserConfiguration config = new SpelParserConfiguration(SpelCompilerMode.IMMEDIATE, null);
        this.parser = new SpelExpressionParser(config);
        this.evaluationContext = stdEvaluationContext;
        this.resolvedVariables = this.resolveAll(this);
    }

    public Object getEvaluateString(String stringToEvaluate, Map<String, Object> context) {
        Expression expression = getExpression(stringToEvaluate);
        if (expression == null) {
            return stringToEvaluate;
        }
        try {
            Object expressionValue = expression.getValue(evaluationContext, context);
            return Optional.ofNullable(expressionValue).orElse(stringToEvaluate);
        } catch (Exception e) {
            log.error("Error evaluating string template expression: '{}'", expression.getExpressionString(),
                    e);
            return stringToEvaluate;
        }
    }

    public Object getEvaluateString(String stringToEvaluate) {
        return getEvaluateString(stringToEvaluate, resolvedVariables);
    }

    private Expression getExpression(String string) {
        return expressionsCache.computeIfAbsent(string, str -> {
            try {
                return parser.parseExpression(str);
            } catch (Exception e) {
                log.error("Error parsing expression: '{}'", str, e);
                return null;
            }
        });
    }

    public static BigDecimal parseToNumber(String numberStr) {
        return new BigDecimal(numberStr);
    }

    public static BigDecimal squareRoot(String numberStr) {
        return BigDecimal.valueOf(Double.parseDouble(numberStr))
                .sqrt(new MathContext(10));
    }

    public static BigDecimal pow(String numberStr, String exponentStr) {
        BigDecimal number = new BigDecimal(numberStr);
        int exponent = Integer.parseInt(exponentStr);
        return number.pow(exponent, new MathContext(10));
    }

    public static BigDecimal getFor(BigDecimal variableValue, String entity) {
        log.info("Getting for entity: {}, number: {}", entity, variableValue);
        if (entity.equals("bEntity")) {
            if (variableValue.compareTo(BigDecimal.ZERO) > 0) {
                return BigDecimal.TEN;
            } else  {
                return BigDecimal.ZERO;
            }
        }

        throw new IllegalArgumentException("Unknown entity: " + entity);
    }

    private Map<String, Object> resolveAll(SpelEvaluator evaluator) {
        Map<String, Object> resolved = new HashMap<>();
        Map<String, String> unresolved = new HashMap<>();

        SpelEvaluator.variables.forEach((k, v) -> {
            if (v instanceof String && v.toString().startsWith("#")) {
                unresolved.put(k, v.toString());
            } else {
                resolved.put(k, v);
            }
        });

        while (!unresolved.isEmpty()) {
            int startingCount = unresolved.size();
            Iterator<Entry<String, String>> iterator = unresolved.entrySet().iterator();

            while (iterator.hasNext()) {
                Map.Entry<String, String> entry = iterator.next();
                try {
                    Object result = evaluator.getEvaluateString(entry.getValue(), resolved);

                    resolved.put(entry.getKey(), result);
                    iterator.remove();
                } catch (Exception e) {
                    // Evaluation failed (likely because a dependency isn't resolved yet).
                    // We do nothing and hope the dependency is resolved in this or the next pass.
                }
            }

            // Safety Check: If we didn't resolve anything this pass, we have a problem
            if (unresolved.size() == startingCount) {
                throw new RuntimeException("Circular dependency or missing variable detected in: " + unresolved.keySet());
            }
        }

        return resolved;
    }

}
