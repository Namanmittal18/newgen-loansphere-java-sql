package com.newgen.loanorigination.controller;

import com.newgen.loanorigination.config.BusinessClock;
import com.newgen.loanorigination.dao.CoreBankingDAO;
import com.newgen.loanorigination.dao.SystemAlertDAO;
import com.newgen.loanorigination.dao.UtilityRunDAO;
import com.newgen.loanorigination.scheduler.CoreBankingScheduler;
import com.newgen.loanorigination.scheduler.OverdueReviewScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/utilities")
public class UtilityController {

    private static final Logger log = LoggerFactory.getLogger(UtilityController.class);

    private final OverdueReviewScheduler overdueReviewScheduler;
    private final CoreBankingScheduler coreBankingScheduler;
    private final UtilityRunDAO utilityRunDAO;
    private final SystemAlertDAO systemAlertDAO;
    private final CoreBankingDAO coreBankingDAO;
    private final BusinessClock businessClock;

    public UtilityController(OverdueReviewScheduler overdueReviewScheduler,
                             CoreBankingScheduler coreBankingScheduler,
                             UtilityRunDAO utilityRunDAO,
                             SystemAlertDAO systemAlertDAO,
                             CoreBankingDAO coreBankingDAO,
                             BusinessClock businessClock) {
        this.overdueReviewScheduler = overdueReviewScheduler;
        this.coreBankingScheduler = coreBankingScheduler;
        this.utilityRunDAO = utilityRunDAO;
        this.systemAlertDAO = systemAlertDAO;
        this.coreBankingDAO = coreBankingDAO;
        this.businessClock = businessClock;
    }

    @GetMapping
    public String showUtilitiesCenter(Model model) {
        model.addAttribute("utilityRuns", utilityRunDAO.findAll());
        model.addAttribute("alerts", systemAlertDAO.findAll());
        model.addAttribute("coreBankingRecords", coreBankingDAO.findAll());
        model.addAttribute("currentBusinessDate", businessClock.getCurrentDate());
        return "utilities/index";
    }

    @PostMapping("/overdue/run")
    public String runOverdueUtilityNow(@RequestParam(value = "simulatedDate", required = false)
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate simulatedDate,
                                       RedirectAttributes redirectAttributes) {
        try {
            OverdueReviewScheduler.UtilityExecutionSummary summary =
                    overdueReviewScheduler.runUtilityNow(simulatedDate);

            int processed = summary.getProcessedCount();
            int alerts = summary.getAlertsCreated();
            if (processed == 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "No pending applications to review.");
            } else {
                redirectAttributes.addFlashAttribute("successMessage", String.format(
                        "Review check completed. %d pending applications reviewed. %d new overdue alerts generated.",
                        processed, alerts));
            }
        } catch (Exception e) {
            log.error("Overdue review check failed", e);
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Overdue review check could not be completed. Please check the server logs.");
        }
        return "redirect:/utilities";
    }

    @PostMapping("/corepush/run")
    public String runCoreDataPushNow(RedirectAttributes redirectAttributes) {
        try {
            CoreBankingScheduler.CorePushExecutionSummary summary = coreBankingScheduler.runCoreDataPushNow();
            int processed = summary.getProcessedCount();
            int synced = summary.getSuccessfulCount();
            if (processed == 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "No pending loan records to synchronize.");
            } else if (synced == processed) {
                redirectAttributes.addFlashAttribute("successMessage",
                        synced + " loan records successfully synchronized with Core Banking.");
            } else if (synced > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", String.format(
                        "%d of %d loan records synchronized with Core Banking. %d failed and will be retried.",
                        synced, processed, processed - synced));
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", String.format(
                        "Synchronization failed for %d pending loan records. They will be retried.",
                        processed));
            }
        } catch (Exception e) {
            log.error("Core Banking synchronization failed", e);
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Core Banking synchronization could not be completed. Please check the server logs.");
        }
        return "redirect:/utilities";
    }
}
