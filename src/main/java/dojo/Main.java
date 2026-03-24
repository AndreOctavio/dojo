package dojo;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// spel test
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);


    public static void main(String[] args) {
        SpelEvaluator spelEvaluator = new SpelEvaluator();
        squareRootExample(spelEvaluator);
        powExample(spelEvaluator);
        getForExample(spelEvaluator);
    }

    private static void squareRootExample(SpelEvaluator spelEvaluator) {
        String expression = "#squareRoot(a)";
        BigDecimal c = (BigDecimal) spelEvaluator.getEvaluateString(expression);
        log.info("Square root example: {}", c);
    };

    private static void powExample(SpelEvaluator spelEvaluator) {
        String expression = "#pow(a,b)";
        BigDecimal c = (BigDecimal) spelEvaluator.getEvaluateString(expression);
        log.info("Pow example: {}", c);
    }

    private static void getForExample(SpelEvaluator spelEvaluator) {
        String expression = "c";
        BigDecimal c = (BigDecimal) spelEvaluator.getEvaluateString(expression);
        log.info("Get For example: {}", c);
    }
}