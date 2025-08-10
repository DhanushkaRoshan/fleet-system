package com.fleet.web;

import com.fleet.dto.ReportFilter;
import com.fleet.dto.SpendReport;
import com.fleet.report.PdfReportWriter;
import com.fleet.service.ReportService;
import com.fleet.service.SettingsService;
import java.time.LocalDate;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;
    private final PdfReportWriter pdfWriter;
    private final SettingsService settingsService;

    public ReportController(ReportService reportService,
                            PdfReportWriter pdfWriter,
                            SettingsService settingsService) {
        this.reportService = reportService;
        this.pdfWriter = pdfWriter;
        this.settingsService = settingsService;
    }

    @ModelAttribute("active")
    String active() {
        return "reports";
    }

    @GetMapping
    public String spend(@ModelAttribute("filter") ReportFilter filter, Model model) {
        model.addAttribute("report", reportService.spendReport(filter));
        return "reports/spend";
    }

    @GetMapping("/spend.pdf")
    @ResponseBody
    public ResponseEntity<byte[]> spendPdf(@ModelAttribute("filter") ReportFilter filter) {
        SpendReport report = reportService.spendReport(filter);
        byte[] pdf = pdfWriter.spendReport(report, settingsService.organization());
        String filename = "fleet-spend-" + LocalDate.now() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(pdf);
    }
}
