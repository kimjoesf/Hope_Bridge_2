package com.hopebridge.model.beneficiary.report;

import com.hopebridge.model.beneficiary.AidDistribution;
import com.hopebridge.model.beneficiary.BeneficiaryProfile;
import com.hopebridge.model.beneficiary.BeneficiaryStatus;
import com.hopebridge.model.core.User;
import com.hopebridge.service.beneficiary.BeneficiaryService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Program-level impact report for a period: reach, aid totals, and the beneficiary caseload. */
public class ProgramImpactReportGenerator extends ImpactReportGenerator {
    private final LocalDate from;
    private final LocalDate to;

    private List<AidDistribution> aid;
    private List<BeneficiaryProfile> profiles;
    private int activeBeneficiaries;

    private Map<String, BigDecimal> totals;
    private Set<Integer> beneficiariesServed;
    private Map<BeneficiaryStatus, Integer> byStatus;
    private Map<String, Integer> byNeed;
    private Map<Integer, Integer> distributionsPerBeneficiary;

    public ProgramImpactReportGenerator(BeneficiaryService service, LocalDate from, LocalDate to) {
        super(service, "Program Impact Report");
        if (from == null || to == null) {
            throw new IllegalArgumentException("Please enter the report period");
        }
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("The end date must not be before the start date");
        }
        this.from = from;
        this.to = to;
    }

    @Override
    protected void collectData() {
        aid = service.listAidBetween(from, to);
        profiles = service.listProfiles();
        activeBeneficiaries = service.countBeneficiaries();
    }

    @Override
    protected void analyzeData() {
        totals = totalsByResource(aid);
        beneficiariesServed = aid.stream().map(AidDistribution::getBeneficiaryId).collect(Collectors.toSet());

        distributionsPerBeneficiary = new TreeMap<>();
        for (AidDistribution item : aid) {
            distributionsPerBeneficiary.merge(item.getBeneficiaryId(), 1, Integer::sum);
        }

        byStatus = new EnumMap<>(BeneficiaryStatus.class);
        for (BeneficiaryStatus status : BeneficiaryStatus.values()) {
            byStatus.put(status, 0);
        }
        byNeed = new TreeMap<>();
        for (BeneficiaryProfile profile : profiles) {
            byStatus.merge(profile.getStatus(), 1, Integer::sum);
            byNeed.merge(service.getNeedName(profile.getNeedId()), 1, Integer::sum);
        }
    }

    @Override
    protected String formatBody() {
        StringBuilder body = new StringBuilder();
        body.append(line("Period", from + " to " + to));
        body.append('\n');

        body.append("REACH\n");
        body.append(line("Aid distributions", aid.size()));
        body.append(line("Beneficiaries served", beneficiariesServed.size()));
        body.append(line("Active beneficiary accounts", activeBeneficiaries));
        body.append(line("Assessed (with profile)", profiles.size()));
        if (activeBeneficiaries > 0) {
            int percent = Math.round(100f * beneficiariesServed.size() / activeBeneficiaries);
            body.append(line("Share of accounts served", Math.min(percent, 100) + "%"));
        }
        body.append('\n');

        body.append("AID DISTRIBUTED BY RESOURCE\n");
        if (totals.isEmpty()) {
            body.append("No aid was distributed in this period.\n");
        } else {
            totals.forEach((resource, quantity) ->
                    body.append(String.format("  %-26s %10s%n", resource, formatQuantity(quantity))));
        }
        body.append('\n');

        if (!distributionsPerBeneficiary.isEmpty()) {
            body.append("DISTRIBUTIONS PER BENEFICIARY\n");
            distributionsPerBeneficiary.forEach((id, count) -> body.append(String.format("  %-38s %4d%n",
                    service.findBeneficiary(id).map(User::getFullName).orElse("User #" + id), count)));
            body.append('\n');
        }

        body.append("CASELOAD BY STATUS (current)\n");
        byStatus.forEach((status, count) -> body.append(String.format("  %-26s %10d%n", status.getLabel(), count)));
        body.append('\n');

        body.append("CASELOAD BY NEED (current)\n");
        if (byNeed.isEmpty()) {
            body.append("No beneficiaries have been assessed yet.\n");
        } else {
            byNeed.forEach((need, count) -> body.append(String.format("  %-26s %10d%n", need, count)));
        }
        return body.toString();
    }
}
