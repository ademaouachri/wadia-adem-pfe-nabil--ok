package com.example.backend.Service;

import com.example.backend.DTO.RepoDashboardDTO;
import com.example.backend.Model.Utilisateur;
import com.example.backend.Repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RepoDashboardService {

    private final ReportRepository reportRepository;

    @Transactional(readOnly = true)
    public RepoDashboardDTO getRecouvreurStats(Utilisateur utilisateur, String point) {
        RepoDashboardDTO dto = new RepoDashboardDTO();
        String matricule = utilisateur.getMatricule();

        // تنظيف الـ String لضمان عدم وجود مسافات
        String filterPoint = (point != null && !point.trim().isEmpty()) ? point.trim() : null;

        // 1. 📈 الحسبة الإجمالية (Global Stats)
        Object globalData = reportRepository.getGlobalReportStats(matricule, filterPoint);
        double totalAmount = 0.0;
        double totalPaid = 0.0;

        if (globalData != null) {
            Object[] row = (Object[]) globalData;
            dto.setTotalClientsGlobal(row[0] != null ? (Long) row[0] : 0L);
            totalAmount = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
            totalPaid = row[2] != null ? ((Number) row[2]).doubleValue() : 0.0;
            dto.setTotalPaidGlobal(BigDecimal.valueOf(totalPaid));
            double remaining = totalAmount - totalPaid;
            dto.setTotalRemainingGlobal(BigDecimal.valueOf(remaining >= 0 ? remaining : 0.0));
        } else {
            dto.setTotalClientsGlobal(0L);
            dto.setTotalPaidGlobal(BigDecimal.ZERO);
            dto.setTotalRemainingGlobal(BigDecimal.ZERO);
        }

        // 2. إجمالي عدد التقارير (تأكد أن الميثود موجودة في الـ Repository)
        Long totalReports = reportRepository.countTotalReportsGlobal(matricule, filterPoint);
        dto.setTotalReportsGlobal(totalReports != null ? totalReports : 0L);

        // 3. 📅 الحسبة الأسبوعية (Weekly Stats)
        LocalDateTime startOfWeek = LocalDate.now().with(DayOfWeek.MONDAY).atStartOfDay();
        LocalDateTime endOfWeek = LocalDateTime.now();

        Long weeklyClients = reportRepository.countWeeklyClients(matricule, startOfWeek, endOfWeek, filterPoint);
        dto.setTotalClientsWeekly(weeklyClients != null ? weeklyClients : 0L);

        Double weeklyPaid = reportRepository.sumWeeklyPaidAmount(matricule, startOfWeek, endOfWeek, filterPoint);
        dto.setTotalPaidWeekly(BigDecimal.valueOf(weeklyPaid != null ? weeklyPaid : 0.0));

        Long weeklyReports = reportRepository.countTotalReportsWeekly(matricule, startOfWeek, endOfWeek, filterPoint);
        dto.setTotalReportsWeekly(weeklyReports != null ? weeklyReports : 0L);

        // 4. 📊 توزيع الحالات (Donut Chart)
        List<Object[]> statusResults = reportRepository.countStatusForRecouvreur(matricule, filterPoint);
        Map<String, Long> statutMap = new HashMap<>();
        if (statusResults != null) {
            for (Object[] row : statusResults) {
                if (row[0] != null) statutMap.put(row[0].toString(), (Long) row[1]);
            }
        }
        dto.setRepartitionParStatut(statutMap);

        // 5. 📉 توزيع الإجراءات (Progress Bars)
        List<Object[]> pointResults = reportRepository.countPointsForRecouvreur(matricule);
        Map<String, Long> pointMap = new HashMap<>();
        if (pointResults != null) {
            for (Object[] row : pointResults) {
                if (row[0] != null) {
                    String label = decodePointCode(row[0].toString());
                    pointMap.put(label, (Long) row[1]);
                }
            }
        }
        dto.setRepartitionParPoint(pointMap);

        // 6. 🔔 التنبيهات
        dto.setActivePromessesCount(reportRepository.countActivePromessesForRecouvreur(matricule));
        dto.setActiveFacilitesCount(reportRepository.countActiveFacilitesForRecouvreur(matricule));

        return dto;
    }

    private String decodePointCode(String code) {
        switch (code) {
            case "P001": return "Visite Terrain";
            case "P002": return "Promesse de règlement";
            case "P003": return "Facilité de paiement";
            case "P004": return "Client injoignable";
            default: return code;
        }
    }
}