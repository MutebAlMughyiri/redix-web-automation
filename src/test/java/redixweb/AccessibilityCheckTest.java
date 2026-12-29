// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.deque.html.axecore.results.AxeResults;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Web;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

/** axe-core, the accessibility check of the redesign (redix-api #231, the tools comment), run on a web page through the same Playwright page. */
public class AccessibilityCheckTest {
    @Test(description = "axe-core analyses the sign-in page", testName = "9db1414a-d504-45d3-bc30-11b79df7a8ba", priority = 1, groups = "accessibility")
    public void axeCoreAnalysesTheSignInPage() {
        final @NotNull Page page = Web.page();
        final @NotNull AxeResults results = new AxeBuilder(page).analyze();
        assertFalse(results.isErrored(), "axe-core's run");
        assertEquals(results.getTestEngine().getName(), "axe-core");
        assertFalse(results.getPasses().isEmpty(), "the rules the sign-in page passes");
    }
}
