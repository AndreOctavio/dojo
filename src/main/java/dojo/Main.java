package dojo;

import java.math.BigDecimal;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// spel test
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static Map<String, Object> variables = Map.of(
            "a", 4L,
            "b", 2L
    );

    public static void main(String[] args) {
        SpelEvaluator spelEvaluator = new SpelEvaluator();
        squareRootExample(spelEvaluator);
        powExample(spelEvaluator);
    }

    private static void squareRootExample(SpelEvaluator spelEvaluator) {
        String expression = "#squareRoot(a)";
        BigDecimal c = (BigDecimal) spelEvaluator.getEvaluateString(expression, variables);
        log.info("Square root example: {}", c);
    };

    private static void powExample(SpelEvaluator spelEvaluator) {
        String expression = "#pow(a,b)";
        BigDecimal c = (BigDecimal) spelEvaluator.getEvaluateString(expression, variables);
        log.info("Pow example: {}", c);
    }
}