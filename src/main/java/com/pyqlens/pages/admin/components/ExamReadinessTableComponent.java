package com.pyqlens.pages.admin.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.pyqlens.models.ExamReadinessRow;

import java.util.ArrayList;
import java.util.List;

public class ExamReadinessTableComponent {

    private final Locator table;

    public ExamReadinessTableComponent(Page page) {
        this.table = page.locator("table")
                .filter(new Locator.FilterOptions().setHasText("Syllabus mapped"))
                .first();
    }

    public boolean isDisplayed() {
        return table.isVisible();
    }

    public List<ExamReadinessRow> getRows() {
        List<ExamReadinessRow> rows = new ArrayList<>();
        Locator bodyRows = table.locator("tbody tr");
        for (int i = 0; i < bodyRows.count(); i++) {
            Locator cells = bodyRows.nth(i).locator("td");
            if (cells.count() < 8) {
                continue;
            }
            rows.add(new ExamReadinessRow(
                    firstLine(cells.nth(0)),
                    firstLine(cells.nth(1)),
                    firstLine(cells.nth(2)),
                    firstLine(cells.nth(3)),
                    firstLine(cells.nth(4)),
                    firstLine(cells.nth(5)),
                    firstLine(cells.nth(6)),
                    firstLine(cells.nth(7))
            ));
        }
        return rows;
    }

    public ExamReadinessRow getRow(String examCode) {
        return getRows().stream()
                .filter(r -> r.exam().equalsIgnoreCase(examCode))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Exam row not found: " + examCode));
    }

    private String firstLine(Locator cell) {
        return cell.innerText().trim().lines().findFirst().orElse("").trim();
    }
}