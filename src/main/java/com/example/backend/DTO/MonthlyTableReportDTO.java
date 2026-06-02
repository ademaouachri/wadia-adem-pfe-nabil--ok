package com.example.backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyTableReportDTO {

    private List<RecouvreurRowDTO> rows;

    private Long totalClientsGlobal;
    private BigDecimal totalPaidGlobal;
    private BigDecimal totalRemainingGlobal;
    private Double globalPaymentPercentage;

    private BigDecimal totalEngagementGlobal;
    private BigDecimal totalMontantAutorise;

    // هذا هو الحقل الذي يسبب الخطأ في الـ Service، تأكد من كتابته بهذا الاسم بالضبط:
    private BigDecimal totalMontantDepassement;

    private List<RankingDTO> topAgencies;
    private List<RankingDTO> topActivities;
    private List<RankingDTO> topMarches;
    private List<RankingDTO> topSegments;
    private List<RankingDTO> topRecouvreurs;
    private List<RankingDTO> topBusinessCenters;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RecouvreurRowDTO {
        private String recouvreurName;
        private Long totalClients;
        private BigDecimal totalPaid;
        private BigDecimal totalRemaining;
        private Double paymentPercentage;

        private BigDecimal engagementGlobal;
        private BigDecimal montantAutorise;
        private BigDecimal montantDepassement;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RankingDTO {
        private String name;
        private BigDecimal totalPaid;
    }
}