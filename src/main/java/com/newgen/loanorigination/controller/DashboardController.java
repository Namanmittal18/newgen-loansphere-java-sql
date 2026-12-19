package com.newgen.loanorigination.controller;

import com.newgen.loanorigination.config.BusinessClock;
import com.newgen.loanorigination.dao.DisbursementDAO;
import com.newgen.loanorigination.dao.LoanApplicationDAO;
import com.newgen.loanorigination.dto.reports.DisbursementSummaryDTO;
import com.newgen.loanorigination.model.LoanApplication;
import com.newgen.loanorigination.model.enums.ApplicationStatus;
import com.newgen.loanorigination.service.CustomerService;
import com.newgen.loanorigination.service.LoanApplicationService;
import com.newgen.loanorigination.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
public class DashboardController {

    private final CustomerService customerService;
    private final LoanApplicationService loanApplicationService;
    private final LoanApplicationDAO loanApplicationDAO;
    private final DisbursementDAO disbursementDAO;
    private final ReportService reportService;
    private final BusinessClock businessClock;

    public DashboardController(CustomerService customerService,
                               LoanApplicationService loanApplicationService,
                               LoanApplicationDAO loanApplicationDAO,
                               DisbursementDAO disbursementDAO,
                               ReportService reportService,
                               BusinessClock businessClock) {
        this.customerService = customerService;
        this.loanApplicationService = loanApplicationService;
        this.loanApplicationDAO = loanApplicationDAO;
        this.disbursementDAO = disbursementDAO;
        this.reportService = reportService;
        this.businessClock = businessClock;
    }

    @GetMapping({"/", "/dashboard"})
    public String showDashboard(Model model) {
        long totalCustomers = customerService.getTotalCustomersCount();
        long totalApplications = loanApplicationDAO.countTotal();

        long draftCount = loanApplicationDAO.countByStatus(ApplicationStatus.DRAFT);
        long underReviewCount = loanApplicationDAO.countByStatus(ApplicationStatus.UNDER_REVIEW);
        long creditApprovalCount = loanApplicationDAO.countByStatus(ApplicationStatus.CREDIT_APPROVAL);
        long rejectedCount = loanApplicationDAO.countByStatus(ApplicationStatus.REJECTED);
        long disbursedCount = loanApplicationDAO.countByStatus(ApplicationStatus.DISBURSED);
        long exitCount = loanApplicationDAO.countByStatus(ApplicationStatus.EXIT);

        int overdueCount = reportService.getOverdueReviews().size();
        BigDecimal totalDisbursedAmount = disbursementDAO.sumTotalDisbursedAmount();

        List<LoanApplication> recentApplications = loanApplicationService.getAllApplications();
        if (recentApplications.size() > 8) {
            recentApplications = recentApplications.subList(0, 8);
        }

        model.addAttribute("totalCustomers", totalCustomers);
        model.addAttribute("totalApplications", totalApplications);
        model.addAttribute("draftCount", draftCount);
        model.addAttribute("underReviewCount", underReviewCount);
        model.addAttribute("creditApprovalCount", creditApprovalCount);
        model.addAttribute("rejectedCount", rejectedCount);
        model.addAttribute("disbursedCount", disbursedCount + exitCount);
        model.addAttribute("overdueCount", overdueCount);
        model.addAttribute("totalDisbursedAmount", totalDisbursedAmount);
        model.addAttribute("recentApplications", recentApplications);

        // Monthly Disbursement Trend (latest 6 calendar months up to business date)
        LocalDate endDate = businessClock.getCurrentDate();
        YearMonth endMonth = YearMonth.from(endDate);
        YearMonth startMonth = endMonth.minusMonths(5);
        LocalDate startDate = startMonth.atDay(1);

        Map<String, BigDecimal> monthlyTotals = new LinkedHashMap<>();
        DateTimeFormatter periodKeyFmt = DateTimeFormatter.ofPattern("yyyy-MM");
        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        for (int i = 0; i < 6; i++) {
            YearMonth ym = startMonth.plusMonths(i);
            monthlyTotals.put(ym.format(periodKeyFmt), BigDecimal.ZERO);
        }

        List<DisbursementSummaryDTO> monthlyRows = reportService.getDisbursementSummary(startDate, endDate, "MONTHLY");
        for (DisbursementSummaryDTO row : monthlyRows) {
            if (row.getDisbursementPeriod() != null && monthlyTotals.containsKey(row.getDisbursementPeriod())) {
                BigDecimal amt = row.getTotalDisbursedAmount() != null ? row.getTotalDisbursedAmount() : BigDecimal.ZERO;
                monthlyTotals.merge(row.getDisbursementPeriod(), amt, BigDecimal::add);
            }
        }

        List<String> disbursementMonthLabels = new ArrayList<>(6);
        List<BigDecimal> disbursementMonthAmounts = new ArrayList<>(6);
        boolean hasMonthlyDisbursements = false;
        for (int i = 0; i < 6; i++) {
            YearMonth ym = startMonth.plusMonths(i);
            BigDecimal total = monthlyTotals.get(ym.format(periodKeyFmt));
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                hasMonthlyDisbursements = true;
            }
            disbursementMonthLabels.add(ym.format(labelFmt));
            disbursementMonthAmounts.add(total);
        }

        model.addAttribute("disbursementMonthLabels", disbursementMonthLabels);
        model.addAttribute("disbursementMonthAmounts", disbursementMonthAmounts);
        model.addAttribute("hasMonthlyDisbursements", hasMonthlyDisbursements);

        return "dashboard";
    }
}
