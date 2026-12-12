package com.pyqlens.models;

import java.util.List;

public record QuestionCardModel(
        String examMetadata,
        String questionPrompt,
        List<String> options,
        String activeLanguageMode,
        boolean answered,
        boolean verified
) {
}