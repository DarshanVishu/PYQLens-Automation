package com.pyqlens.models;

public record ExamReadinessRow(
        String exam,
        String readyPercent,
        String yearsOfFive,
        String explained,
        String topConceptsOnePagers,
        String syllabusMapped,
        String readingPerLine,
        String cutOffs
) {
}