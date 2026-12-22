package com.hopebridge.model.beneficiary.report;

import com.hopebridge.model.beneficiary.AidDistribution;
import com.hopebridge.model.beneficiary.BeneficiaryProfile;
import com.hopebridge.model.core.User;
import com.hopebridge.service.beneficiary.BeneficiaryService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Impact report for one beneficiary: profile, every aid distribution, and totals. */
public class BeneficiaryImpactReportGenerator extends ImpactReportGenerator {
    private final int beneficiaryId;

    private User beneficiary;
    private BeneficiaryProfile profile;
    private List<AidDistribution> aid;

    private Map<String, BigDecimal> totals;
    private LocalDateTime firstAid;
    private LocalDateTime lastAid;

    public BeneficiaryImpactReportGenerator(BeneficiaryService service, int beneficiaryId) {
        super(service, "Beneficiary Impact Report");
        if (beneficiaryId <= 0) {
            throw new IllegalArgumentException("Please select a beneficiary");
        }
        this.beneficiaryId = beneficiaryId;
    }

    @Override
    protected void collectData() {
        beneficiary = service.findBeneficiary(beneficiaryId)
                .orElseThrow(() -> new IllegalArgumentException("Beneficiary not found"));
        profile = service.findProfile(beneficiaryId).orElse(null);
        aid = service.listAidByBeneficiary(beneficiaryId);
    }

    @Override
    protected void analyzeData() {
        totals = totalsByResource(aid);
        firstAid = aid.stream().map(AidDistribution::getDistributedAt).min(Comparator.naturalOrder()).orElse(null);
        lastAid = aid.stream().map(AidDistribution::getDistributedAt).max(Comparator.naturalOrder()).orElse(null);
    }

    @Override
    protected String formatBody() {
        StringBuilder body = new StringBuilder();
        body.append("BENEFICIARY\n");
        body.append(line("Name", beneficiary.getFullName()));
        body.append(line("Email", beneficiary.getEmail()));
        if (beneficiary.getPhone() != null && !beneficiary.getPhone().isBlank()) {
            body.append(line("Phone", beneficiary.getPhone()));
        }
        if (!beneficiary.isActive()) {
            body.append(line("Account", "Deactivated"));
        }
        body.append('\n');

        body.append("ASSESSMENT\n");
        if (profile == null) {
            body.append("No assessment has been recorded yet.\n");
        } else {
            body.append(line("Need", service.getNeedName(profile.getNeedId())));
            body.append(line("Status", profile.getStatus().getLabel()));
            if (profile.getNotes() != null) {
                body.append(line("Notes", profile.getNotes()));
            }
        }
        body.append('\n');

        body.append("AID RECEIVED\n");
        if (aid.isEmpty()) {
            body.append("No aid has been distributed yet.\n");
            return body.toString();
        }
        body.append(String.format("%-12s %-26s %10s  %s%n", "Date", "Resource", "Quantity", "Notes"));
        body.append(THIN_RULE).append('\n');
        for (AidDistribution item : aid) {
            body.append(String.format("%-12s %-26s %10s  %s%n",
                    item.getDistributedAt().toLocalDate(),
                    item.getResource(),
                    formatQuantity(item.getQuantity()),
                    item.getNotes() == null ? "" : item.getNotes()));
        }
        body.append('\n');

        body.append("IMPACT SUMMARY\n");
        body.append(line("Distributions", aid.size()));
        body.append(line("Different resources", totals.size()));
        body.append(line("First aid received", firstAid.toLocalDate()));
        body.append(line("Most recent aid", lastAid.toLocalDate()));
        body.append(line("Days since last aid", ChronoUnit.DAYS.between(lastAid.toLocalDate(), LocalDate.now())));
        body.append("Total by resource:\n");
        totals.forEach((resource, quantity) ->
                body.append(String.format("  %-26s %10s%n", resource, formatQuantity(quantity))));
        return body.toString();
    }
}
