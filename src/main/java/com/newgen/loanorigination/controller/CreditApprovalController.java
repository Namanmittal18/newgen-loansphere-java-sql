package com.newgen.loanorigination.controller;

import com.newgen.loanorigination.config.BusinessClock;
import com.newgen.loanorigination.dao.ApplicationHistoryDAO;
import com.newgen.loanorigination.exception.InvalidApplicationStateException;
import com.newgen.loanorigination.model.ApplicationHistory;
import com.newgen.loanorigination.model.LoanApplication;
import com.newgen.loanorigination.model.enums.ApplicationStatus;
import com.newgen.loanorigination.service.LoanApplicationService;
import com.newgen.loanorigination.service.PdfGenerationService;
import com.newgen.loanorigination.service.ReviewerService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/credit")
public class CreditApprovalController {

    private final ReviewerService reviewerService;
    private final LoanApplicationService loanApplicationService;
    private final PdfGenerationService pdfGenerationService;
    private final ApplicationHistoryDAO applicationHistoryDAO;
    private final BusinessClock businessClock;

    @org.springframework.beans.factory.annotation.Autowired
    public CreditApprovalController(ReviewerService reviewerService,
                                    LoanApplicationService loanApplicationService,
                                    PdfGenerationService pdfGenerationService,
                                    ApplicationHistoryDAO applicationHistoryDAO,
                                    BusinessClock businessClock) {
        this.reviewerService = reviewerService;
        this.loanApplicationService = loanApplicationService;
        this.pdfGenerationService = pdfGenerationService;
        this.applicationHistoryDAO = applicationHistoryDAO;
        this.businessClock = businessClock;
    }

    public CreditApprovalController(ReviewerService reviewerService,
                                    LoanApplicationService loanApplicationService,
                                    PdfGenerationService pdfGenerationService) {
        this(reviewerService, loanApplicationService, pdfGenerationService, null, null);
    }

    @GetMapping
    public String listApprovedApplications(Model model) {
        List<LoanApplication> approved = reviewerService.getCreditApprovalPending();
        model.addAttribute("approvedApplications", approved);
        return "credit/list";
    }

    @GetMapping("/{id}")
    public String viewCreditDetails(@PathVariable("id") Long id, Model model) {
        return "redirect:/applications/" + id;
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadApplicationFormPdf(@PathVariable("id") Long id) {
        LoanApplication app = loanApplicationService.getApplicationById(id);
        byte[] pdfBytes = pdfGenerationService.generateApplicationFormPdf(app, app.getCustomer());

        String filename = String.format("ApplicationForm_%s.pdf", app.getApplicationNumber());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<byte[]> submitCreditApproval(@PathVariable("id") Long id) {
        LoanApplication app = loanApplicationService.getApplicationById(id);
        if (app.getStatus() != ApplicationStatus.CREDIT_APPROVAL) {
            throw new InvalidApplicationStateException(
                    "Credit approval can only be submitted for applications in CREDIT_APPROVAL status.");
        }
        boolean alreadyRecorded = loanApplicationService.getApplicationHistory(id).stream()
                .anyMatch(h -> "CREDIT_APPROVAL_SUBMITTED".equals(h.getAction()));
        if (!alreadyRecorded) {
            applicationHistoryDAO.save(new ApplicationHistory(
                    null,
                    id,
                    "CREDIT_APPROVAL_SUBMITTED",
                    ApplicationStatus.CREDIT_APPROVAL.name(),
                    ApplicationStatus.CREDIT_APPROVAL.name(),
                    "CREDIT_AUTHORITY",
                    businessClock != null ? businessClock.getCurrentDateTime() : java.time.LocalDateTime.now(),
                    "Credit approval submitted and Application Form PDF generated."
            ));
        }
        byte[] pdfBytes = pdfGenerationService.generateApplicationFormPdf(app, app.getCustomer());
        String filename = String.format("ApplicationForm_%s.pdf", app.getApplicationNumber());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/{id}/reject")
    public String rejectApplication(@PathVariable("id") Long id,
                                    @RequestParam("reviewerCode") String reviewerCode,
                                    @RequestParam("rejectionReason") String rejectionReason,
                                    RedirectAttributes redirectAttributes) {
        try {
            reviewerService.processReviewDecision(id, reviewerCode, ApplicationStatus.REJECTED, rejectionReason);
            redirectAttributes.addFlashAttribute("successMessage", "Application rejected by credit authority.");
            return "redirect:/credit";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/credit/" + id;
        }
    }
}
