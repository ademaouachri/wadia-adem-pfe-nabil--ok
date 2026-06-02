package com.example.backend.Repository;

import com.example.backend.Model.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ReportRepository extends JpaRepository<Report, UUID> {

    List<Report> findByCli(String cli);
    List<Report> findByCreatedBy(String createdBy);
    List<Report> findByCreatedByAndCreationDateBetween(String createdBy, LocalDateTime start, LocalDateTime end);

    @Query("""
        SELECT 
            COUNT(DISTINCT r.cli), 
            COALESCE(SUM(r.amount), 0.0), 
            COALESCE(SUM(r.paidAmount), 0.0)
        FROM Report r 
        WHERE r.createdBy = :matricule
          AND (:point IS NULL OR r.point = :point)
    """)
    Object getGlobalReportStats(@Param("matricule") String matricule, @Param("point") String point);

    @Query("""
        SELECT COUNT(DISTINCT r.cli) 
        FROM Report r 
        WHERE r.createdBy = :matricule 
          AND r.creationDate BETWEEN :startOfWeek AND :endOfWeek
          AND (:point IS NULL OR r.point = :point)
    """)
    Long countWeeklyClients(@Param("matricule") String matricule,
                            @Param("startOfWeek") LocalDateTime startOfWeek,
                            @Param("endOfWeek") LocalDateTime endOfWeek,
                            @Param("point") String point);

    @Query("""
        SELECT COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        WHERE r.createdBy = :matricule 
          AND r.creationDate BETWEEN :startOfWeek AND :endOfWeek
          AND (:point IS NULL OR r.point = :point)
    """)
    Double sumWeeklyPaidAmount(@Param("matricule") String matricule,
                               @Param("startOfWeek") LocalDateTime startOfWeek,
                               @Param("endOfWeek") LocalDateTime endOfWeek,
                               @Param("point") String point);

    @Query("""
        SELECT COUNT(r) 
        FROM Report r 
        WHERE r.createdBy = :matricule 
          AND (:point IS NULL OR r.point = :point)
    """)
    Long countTotalReportsGlobal(@Param("matricule") String matricule, @Param("point") String point);

    @Query("""
        SELECT COUNT(r) 
        FROM Report r 
        WHERE r.createdBy = :matricule 
          AND r.creationDate BETWEEN :startOfWeek AND :endOfWeek
          AND (:point IS NULL OR r.point = :point)
    """)
    Long countTotalReportsWeekly(@Param("matricule") String matricule,
                                 @Param("startOfWeek") LocalDateTime startOfWeek,
                                 @Param("endOfWeek") LocalDateTime endOfWeek,
                                 @Param("point") String point);

    @Query("""
        SELECT r.status, COUNT(r) 
        FROM Report r 
        WHERE r.createdBy = :matricule 
          AND (:point IS NULL OR r.point = :point)
        GROUP BY r.status
    """)
    List<Object[]> countStatusForRecouvreur(@Param("matricule") String matricule, @Param("point") String point);

    @Query("""
        SELECT r FROM Report r 
        WHERE (:point IS NULL OR r.point = :point)
          AND (:status IS NULL OR r.status = :status)
        ORDER BY r.creationDate DESC
    """)
    List<Report> findAllFiltered(@Param("point") String point, @Param("status") com.example.backend.Model.PaymentStatus status);

    @Query("SELECT r.point, COUNT(r) FROM Report r WHERE r.createdBy = :matricule GROUP BY r.point")
    List<Object[]> countPointsForRecouvreur(@Param("matricule") String matricule);

    @Query("SELECT COUNT(r) FROM Report r WHERE r.createdBy = :matricule AND r.point = 'P002' AND r.status != 'PAYE'")
    Long countActivePromessesForRecouvreur(@Param("matricule") String matricule);

    @Query("SELECT COUNT(r) FROM Report r WHERE r.createdBy = :matricule AND r.point = 'P003' AND r.status != 'PAYE'")
    Long countActiveFacilitesForRecouvreur(@Param("matricule") String matricule);

    List<Report> findByCreationDateBetween(LocalDateTime start, LocalDateTime end);


    // ==================== QUERIES RAPPORT MENSUEL GLOBAL S001 ====================

    // 1. جلب بيانات الجدول الرئيسي مجمعة بـ c.encours الصافي والنهائي 🔥
    // تأكد من تحديث هذا الاستعلام في ReportRepository.java
    @Query("""
        SELECT 
            r.createdBy, 
            COUNT(DISTINCT r.cli), 
            COALESCE(SUM(r.paidAmount), 0.0), 
            COALESCE(SUM(r.amount), 0.0),
            COALESCE(SUM(c.engagementGlobal), 0.0),
            COALESCE(SUM(c.montantAutorise), 0.0),
            COALESCE(SUM(c.montantDepassement), 0.0)
        FROM Report r 
        LEFT JOIN Client c ON r.cli = c.cli 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth
        GROUP BY r.createdBy
    """)
    List<Object[]> getAdvancedRecouvreursMonthlyTableStats(@Param("startOfMonth") LocalDateTime startOfMonth,
                                                           @Param("endOfMonth") LocalDateTime endOfMonth);

    @Query("""
        SELECT c.agencyCode, COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        JOIN Client c ON r.cli = c.cli 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth 
        GROUP BY c.agencyCode 
        ORDER BY SUM(r.paidAmount) DESC
    """)
    List<Object[]> getTopAgenciesMonthly(@Param("startOfMonth") LocalDateTime startOfMonth,
                                         @Param("endOfMonth") java.time.LocalDateTime endOfMonth);

    @Query("""
        SELECT c.activityCode, COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        JOIN Client c ON r.cli = c.cli 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth 
        GROUP BY c.activityCode 
        ORDER BY SUM(r.paidAmount) DESC
    """)
    List<Object[]> getTopActivitiesMonthly(@Param("startOfMonth") LocalDateTime startOfMonth,
                                           @Param("endOfMonth") LocalDateTime endOfMonth);

    @Query("""
        SELECT c.marchetCode, COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        JOIN Client c ON r.cli = c.cli 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth 
        GROUP BY c.marchetCode 
        ORDER BY SUM(r.paidAmount) DESC
    """)
    List<Object[]> getTopMarchesMonthly(@Param("startOfMonth") LocalDateTime startOfMonth,
                                        @Param("endOfMonth") LocalDateTime endOfMonth);

    @Query("""
        SELECT c.segmentCode, COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        JOIN Client c ON r.cli = c.cli 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth 
        GROUP BY c.segmentCode 
        ORDER BY SUM(r.paidAmount) DESC
    """)
    List<Object[]> getTopSegmentsMonthly(@Param("startOfMonth") LocalDateTime startOfMonth,
                                         @Param("endOfMonth") LocalDateTime endOfMonth);

    @Query("""
        SELECT r.createdBy, COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth 
        GROUP BY r.createdBy 
        ORDER BY SUM(r.paidAmount) DESC
    """)
    List<Object[]> getTopRecouvreursMonthly(@Param("startOfMonth") LocalDateTime startOfMonth,
                                            @Param("endOfMonth") LocalDateTime endOfMonth);

    @Query("""
        SELECT c.businessCenterCode, COALESCE(SUM(r.paidAmount), 0.0) 
        FROM Report r 
        JOIN Client c ON r.cli = c.cli 
        WHERE r.creationDate BETWEEN :startOfMonth AND :endOfMonth 
        GROUP BY c.businessCenterCode 
        ORDER BY SUM(r.paidAmount) DESC
    """)
    List<Object[]> getTopBusinessCentersMonthly(@Param("startOfMonth") LocalDateTime startOfMonth,
                                                @Param("endOfMonth") LocalDateTime endOfMonth);
}