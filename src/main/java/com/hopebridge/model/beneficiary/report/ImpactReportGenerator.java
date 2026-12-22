package com.hopebridge.model.beneficiary.report;

import com.hopebridge.model.beneficiary.AidDistribution;
import com.hopebridge.service.beneficiary.BeneficiaryService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Template Method pattern: {@link #generateReport()} fixes the order of the report steps
 * (header, collect data, analyze data, body, footer). Subclasses supply the data and analysis
 * for one kind of impact report; the header and footer steps have defaults they may override.
 */
public abstract class ImpactReportGenerator {
    protected static final String RULE = "=".repeat(64);
    protected static final String THIN_RULE = "-".repeat(64);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    protected final BeneficiaryService service;
    private final String title;

    protected ImpactReportGenerator(BeneficiaryService service, String title) {
        if (service == null) {
            throw new IllegalArgumentException("BeneficiaryService is required");
        }
        this.service = service;
        this.title = title;
    }

    /** The template method. Final so no report type can change the sequence. */
    public final String generateReport() {
        StringBuilder report = new StringBuilder();
        report.append(buildHeader());
        collectData();
        analyzeData();
        report.append(formatBody());
        report.append(buildFooter());
        return report.toString();
    }

    protected String buildHeader() {
        return RULE + "\n"
                + "HOPEBRIDGE - " + title.toUpperCase() + "\n"
                + "Generated: " + LocalDateTime.now().format(STAMP) + "\n"
                + RULE + "\n\n";
    }

    /** Step 2: load the records this report is about. */
    protected abstract void collectData();

    /** Step 3: compute the figures from the collected records. */
    protected abstract void analyzeData();

    /** Step 4: the report-specific body text. */
    protected abstract String formatBody();

    protected String buildFooter() {
        return "\n" + THIN_RULE + "\n"
                + "This report is generated from HopeBridge records.\n"
                + "To keep a copy, use Print (your system's \"Print to PDF\") or Save.\n"
                + RULE + "\n";
    }

    // ---------------------------------------------------------------- helpers shared by the reports

    /** Total quantity per resource name, sorted by name. */
    protected static Map<String, BigDecimal> totalsByResource(List<AidDistribution> aid) {
        Map<String, BigDecimal> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (AidDistribution item : aid) {
            totals.merge(item.getResource(), item.getQuantity(), BigDecimal::add);
        }
        return totals;
    }

    protected static String formatQuantity(BigDecimal quantity) {
        return quantity == null ? "0" : quantity.stripTrailingZeros().toPlainString();
    }

    protected static String line(String label, Object value) {
        return String.format("%-28s %s%n", label + ":", value);
    }
}
