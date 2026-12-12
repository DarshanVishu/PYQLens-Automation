package com.pyqlens.utils;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.pyqlens.config.ConfigManager;

public final class WaitUtils {

    private WaitUtils() {
    }

    public static void waitForDomReady(Page page) {
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
    }

    public static void waitForVisible(Locator locator) {
        locator.waitFor(new Locator.WaitForOptions().setTimeout(ConfigManager.getDefaultTimeoutMs()));
    }
}