package com.santasneak.interrogation;

public interface ExcuseEvaluator {
    String name();

    ExcuseResult evaluate(String excuseText, InterrogationContext context);
}
