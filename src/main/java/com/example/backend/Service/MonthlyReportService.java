package com.example.backend.Service;

import com.example.backend.DTO.MonthlyTableReportDTO;
import com.example.backend.Model.Utilisateur;
import com.example.backend.Repository.ReportRepository;
import com.example.backend.Repository.UtilisateurRepository; // أضفنا هذا
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MonthlyReportService {

    private final ReportRepository reportRepository;
    private final TemplateEngine templateEngine;
    private final EmailService emailService;
    private final UtilisateurRepository utilisateurRepository; // حقن الريبوزيتوري

    // ... (باقي الميثودات: getMonthlyTableReportAdvanced و generateMonthlyReportPdfS001 تظل كما هي) ...

    @Transactional(readOnly = true)
    public MonthlyTableReportDTO getMonthlyTableReportAdvanced() {
        // ... (نفس الكود السابق لا تغيير فيه) ...
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime endOfMonth = LocalDate.now().with(TemporalAdjusters.lastDayOfMonth()).atTime(23, 59, 59);

        MonthlyTableReportDTO report = new MonthlyTableReportDTO();
        List<MonthlyTableReportDTO.RecouvreurRowDTO> rows = new ArrayList<>();

        long globalClients = 0;
        BigDecimal globalPaid = BigDecimal.ZERO;
        BigDecimal globalTotalAmount = BigDecimal.ZERO;
        BigDecimal globalEngagement = BigDecimal.ZERO;
        BigDecimal globalAutorise = BigDecimal.ZERO;
        BigDecimal globalDepassement = BigDecimal.ZERO;

        List<Object[]> rawRows = reportRepository.getAdvancedRecouvreursMonthlyTableStats(startOfMonth, endOfMonth);

        if (rawRows != null) {
            for (Object[] row : rawRows) {
                String name = row[0] != null ? row[0].toString() : "UNKNOWN";
                long clients = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                BigDecimal paid = row[2] != null ? BigDecimal.valueOf(((Number) row[2]).doubleValue()) : BigDecimal.ZERO;
                BigDecimal total = row[3] != null ? BigDecimal.valueOf(((Number) row[3]).doubleValue()) : BigDecimal.ZERO;
                BigDecimal engagement = row[4] != null ? BigDecimal.valueOf(((Number) row[4]).doubleValue()) : BigDecimal.ZERO;
                BigDecimal autorise = row[5] != null ? BigDecimal.valueOf(((Number) row[5]).doubleValue()) : BigDecimal.ZERO;
                BigDecimal depassement = row[6] != null ? BigDecimal.valueOf(((Number) row[6]).doubleValue()) : BigDecimal.ZERO;

                BigDecimal remaining = total.subtract(paid).compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : total.subtract(paid);
                double percentage = total.compareTo(BigDecimal.ZERO) > 0 ? (paid.doubleValue() / total.doubleValue()) * 100 : 0.0;

                rows.add(new MonthlyTableReportDTO.RecouvreurRowDTO(
                        name, clients, paid, remaining, Math.round(percentage * 100.0) / 100.0,
                        engagement, autorise, depassement
                ));

                globalClients += clients;
                globalPaid = globalPaid.add(paid);
                globalTotalAmount = globalTotalAmount.add(total);
                globalEngagement = globalEngagement.add(engagement);
                globalAutorise = globalAutorise.add(autorise);
                globalDepassement = globalDepassement.add(depassement);
            }
        }

        report.setRows(rows);
        report.setTotalClientsGlobal(globalClients);
        report.setTotalPaidGlobal(globalPaid);
        report.setTotalRemainingGlobal(globalTotalAmount.subtract(globalPaid).compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : globalTotalAmount.subtract(globalPaid));
        report.setGlobalPaymentPercentage(globalTotalAmount.compareTo(BigDecimal.ZERO) > 0 ? Math.round((globalPaid.doubleValue() / globalTotalAmount.doubleValue()) * 100 * 100.0) / 100.0 : 0.0);
        report.setTotalEngagementGlobal(globalEngagement);
        report.setTotalMontantAutorise(globalAutorise);
        report.setTotalMontantDepassement(globalDepassement);

        report.setTopRecouvreurs(mapToRankingDTO(reportRepository.getTopRecouvreursMonthly(startOfMonth, endOfMonth)));
        report.setTopAgencies(mapToRankingDTO(reportRepository.getTopAgenciesMonthly(startOfMonth, endOfMonth)));
        report.setTopActivities(mapToRankingDTO(reportRepository.getTopActivitiesMonthly(startOfMonth, endOfMonth)));
        report.setTopMarches(mapToRankingDTO(reportRepository.getTopMarchesMonthly(startOfMonth, endOfMonth)));
        report.setTopSegments(mapToRankingDTO(reportRepository.getTopSegmentsMonthly(startOfMonth, endOfMonth)));
        report.setTopBusinessCenters(mapToRankingDTO(reportRepository.getTopBusinessCentersMonthly(startOfMonth, endOfMonth)));

        return report;
    }

    @Transactional(readOnly = true)
    public byte[] generateMonthlyReportPdfS001() {
        // ... (نفس الكود السابق لا تغيير فيه) ...
        try {
            MonthlyTableReportDTO data = this.getMonthlyTableReportAdvanced();
            Context context = new Context();
            context.setVariable("dateGeneration", LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            context.setVariable("rows", data.getRows());
            context.setVariable("totalClientsGlobal", data.getTotalClientsGlobal());
            context.setVariable("totalPaidGlobal", data.getTotalPaidGlobal());
            context.setVariable("totalRemainingGlobal", data.getTotalRemainingGlobal());
            context.setVariable("globalPaymentPercentage", data.getGlobalPaymentPercentage());
            context.setVariable("totalEngagementGlobal", data.getTotalEngagementGlobal());
            context.setVariable("totalMontantAutorise", data.getTotalMontantAutorise());
            context.setVariable("totalMontantDepassement", data.getTotalMontantDepassement());
            context.setVariable("topRecouvreurs", data.getTopRecouvreurs());
            context.setVariable("topAgencies", data.getTopAgencies());
            context.setVariable("topActivities", data.getTopActivities());
            context.setVariable("topMarches", data.getTopMarches());
            context.setVariable("topSegments", data.getTopSegments());
            context.setVariable("topBusinessCenters", data.getTopBusinessCenters());

            String htmlContent = templateEngine.process("rapport_mensuel_global", context);
            try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                ITextRenderer renderer = new ITextRenderer();
                renderer.setDocumentFromString(htmlContent);
                renderer.layout();
                renderer.createPDF(bos);
                return bos.toByteArray();
            }
        } catch (Exception e) {
            log.error("❌ Erreur PDF : {}", e.getMessage());
            return new byte[0];
        }
    }

    @Scheduled(fixedRate = 180000, initialDelay = 5000)
    public void autoGenerateAndSendReportToS001() {
        try {
            byte[] pdfBytes = this.generateMonthlyReportPdfS001();
            if (pdfBytes == null || pdfBytes.length == 0) return;

            // 1. البحث عن مدير الـ S001
            String managerEmail = utilisateurRepository.findAll().stream()
                    .filter(u -> u.getProfil() != null && u.getProfil().getStructure() != null
                            && "S001".equalsIgnoreCase(u.getProfil().getStructure().name()))
                    .map(Utilisateur::getEmail)
                    .findFirst()
                    .orElse("ademawchri04@gmail.com"); // إيميل افتراضي

            String fileName = "Rapport_S001_" + System.currentTimeMillis() + ".pdf";
            String directoryPath = "C:\\Rapports_GTI\\";
            new File(directoryPath).mkdirs();

            try (FileOutputStream fos = new FileOutputStream(directoryPath + fileName)) {
                fos.write(pdfBytes);
            }

            // 2. إرسال الإيميل للمدير الذي تم العثور عليه
            emailService.sendReportWithAttachment(managerEmail, "Rapport Mensuel Global S001", "Bonjour,\n\nVeuillez trouver le rapport ci-joint.", pdfBytes, fileName);
            log.info("✅ Rapport mensuel envoyé avec succès à : {}", managerEmail);

        } catch (Exception e) {
            log.error("❌ Erreur Cron Job : {}", e.getMessage());
        }
    }

    private List<MonthlyTableReportDTO.RankingDTO> mapToRankingDTO(List<Object[]> rawList) {
        // ... (نفس الكود السابق لا تغيير فيه) ...
        if (rawList == null) return List.of();
        return rawList.stream()
                .map(obj -> new MonthlyTableReportDTO.RankingDTO(
                        obj[0] != null ? obj[0].toString() : "UNKNOWN",
                        BigDecimal.valueOf(((Number) (obj[1] != null ? obj[1] : 0.0)).doubleValue())
                ))
                .collect(Collectors.toList());
    }
}   