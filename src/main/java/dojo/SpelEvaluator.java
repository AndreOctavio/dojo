package dojo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Map;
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
        } catch (NoSuchMethodException e) {
            log.error("Error registering functions", e);
        }

        SpelParserConfiguration config = new SpelParserConfiguration(SpelCompilerMode.IMMEDIATE, null);
        this.parser = new SpelExpressionParser(config);
        this.evaluationContext = stdEvaluationContext;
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
}
