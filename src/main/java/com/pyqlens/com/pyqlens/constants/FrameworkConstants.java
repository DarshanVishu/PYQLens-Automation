package com.pyqlens.com.pyqlens.constants;

import java.util.List;

public final class FrameworkConstants {

    private FrameworkConstants() {
    }

    public static final int DEFAULT_TIMEOUT_MS = 30_000;
    public static final int SHORT_TIMEOUT_MS = 5_000;

    public static final String ARTIFACTS_DIR = "target/artifacts";
    public static final String ALLURE_RESULTS_DIR = "target/allure-results";

    public static final String TEST_DATA_DIR = "testdata/";
    public static final String CONFIG_FILE_PATH = "config/config.properties";

    public static final List<String> DEFAULT_WCAG_TAGS = List.of(
            "wcag2a", "wcag2aa", "wcag21a", "wcag21aa"
    );
}