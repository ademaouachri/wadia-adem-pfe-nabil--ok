package com.example.backend.Service;

import com.example.backend.DTO.DashboardStats;
import com.example.backend.DTO.MonthlyEvolutionDTO;
import com.example.backend.DTO.SelectionOptionsDTO;
import com.example.backend.Model.*;
import com.example.backend.Repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RE_commercialService {

    private final ClientRepository clientRepository;
    private final ZoneRepository zoneRepository;
    private final RegionRepository regionRepository;
    private final SegmentRepository segmentRepository;
    private final ActiviteRepository activiteRepository;
    private final MarcheRepository marcheRepository;
    private final AgenceRepository agenceRepository;
    private final CentreAffaireRepository centreAffaireRepository;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "totalImpayeAmount", "totalCommitment", "totalAuthorization",
            "outstanding", "totalDaysImpaye", "totalDaysSdb",
            "createdAt", "updatedAt", "totalDepassement", "totalSdbAmount"
    );

    @Transactional(readOnly = true)
    public DashboardStats getDashboardData(Utilisateur utilisateur, String structure, LocalDateTime startDate) {
        Profil profil = utilisateur.getProfil();
        if (profil == null) return new DashboardStats();

        String effectiveStructure = extractStructure(utilisateur);
        List<String> agencyCodes = extractAgencyCodes(utilisateur);
        List<String> zoneCodes = extractZoneCodes(utilisateur);
        List<String> regionCodes = extractRegionCodes(utilisateur);

        List<String> activityCodes = (profil.getActivite() == 1 && utilisateur.getActivites() != null) ?
                utilisateur.getActivites().stream().map(Activite::getCode).toList() : null;
        List<String> marcheCodes = (profil.getMarche() == 1 && utilisateur.getMarches() != null) ?
                utilisateur.getMarches().stream().map(Marche::getCode).toList() : null;
        List<String> segmentCodes = (profil.getSegment() == 1 && utilisateur.getSegments() != null) ?
                utilisateur.getSegments().stream().map(Segment::getCode).toList() : null;
        List<String> businessCenterCodes = (profil.getCentreAffaire() == 1 && utilisateur.getCentreAffaires() != null) ?
                utilisateur.getCentreAffaires().stream().map(CentreAffaire::getCode).toList() : null;

        DashboardStats stats = clientRepository.getDashboardGlobalStats(
                agencyCodes, zoneCodes, regionCodes, activityCodes, marcheCodes,
                segmentCodes, businessCenterCodes, null, "N", effectiveStructure, null, null, null, startDate
        );

        List<MonthlyEvolutionDTO> monthlyStats = clientRepository.getDashboardMonthlyStats(
                agencyCodes, zoneCodes, regionCodes, effectiveStructure
        );

        if (stats != null) {
            stats.setMonthlyEvolution(monthlyStats);
        } else {
            stats = new DashboardStats();
            stats.setMonthlyEvolution(monthlyStats);
        }
        return stats;
    }

    @Transactional(readOnly = true)
    public List<Client> getClientsForUser(Utilisateur utilisateur, String agencyCode, String activityCode,
                                          String marcheCode, String segmentCode, String businessCenterCode,
                                          String zoneCode, String regionCode, String postalCode, String isCloture,
                                          String structure, String fullName, String clientGroup, String createdBy,
                                          LocalDateTime startDate, String sortBy, String sortDir) {

        Profil profil = utilisateur.getProfil();
        if (profil == null) return List.of();

        String effectiveStructure = extractStructure(utilisateur);
        List<String> agencyCodes = extractAgencyCodes(utilisateur);
        List<String> zoneCodes = extractZoneCodes(utilisateur);
        List<String> regionCodes = extractRegionCodes(utilisateur);
        List<String> businessCenterCodes = (profil.getCentreAffaire() == 1 && utilisateur.getCentreAffaires() != null) ?
                utilisateur.getCentreAffaires().stream().map(CentreAffaire::getCode).toList() : null;

        // تطبيق الفلترة إذا تم إرسال قيمة من الواجهة
        if (zoneCode != null && !zoneCode.isBlank()) zoneCodes = List.of(zoneCode);
        if (regionCode != null && !regionCode.isBlank()) regionCodes = List.of(regionCode);
        if (agencyCode != null && !agencyCode.isBlank()) agencyCodes = List.of(agencyCode);
        if (businessCenterCode != null && !businessCenterCode.isBlank()) businessCenterCodes = List.of(businessCenterCode);

        List<String> activityCodes = (profil.getActivite() == 1 && utilisateur.getActivites() != null) ?
                utilisateur.getActivites().stream().map(Activite::getCode).toList() : null;
        List<String> marcheCodes = (profil.getMarche() == 1 && utilisateur.getMarches() != null) ?
                utilisateur.getMarches().stream().map(Marche::getCode).toList() : null;
        List<String> segmentCodes = (profil.getSegment() == 1 && utilisateur.getSegments() != null) ?
                utilisateur.getSegments().stream().map(Segment::getCode).toList() : null;

        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) sortBy = "totalImpayeAmount";
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();

        return clientRepository.findByPerimetre(
                agencyCodes, zoneCodes, regionCodes, activityCodes, marcheCodes,
                segmentCodes, businessCenterCodes, postalCode, isCloture,
                effectiveStructure, fullName, clientGroup, createdBy, startDate, sort
        );
    }

    private String extractStructure(Utilisateur u) {
        return (u.getProfil().getStructure() != null) ? u.getProfil().getStructure().name() : null;
    }

    private List<String> extractAgencyCodes(Utilisateur u) {
        return (u.getProfil().getAgence() == 1 && u.getAgences() != null) ? u.getAgences().stream().map(Agence::getCode).toList() : null;
    }

    private List<String> extractZoneCodes(Utilisateur u) {
        return (u.getProfil().getZone() == 1 && u.getZones() != null) ? u.getZones().stream().map(Zone::getCode).toList() : null;
    }

    private List<String> extractRegionCodes(Utilisateur u) {
        return (u.getProfil().getRegion() == 1 && u.getRegions() != null) ? u.getRegions().stream().map(Region::getCode).toList() : null;
    }

    @Transactional(readOnly = true)
    public SelectionOptionsDTO getSelectionOptions(Utilisateur utilisateur) {
        Profil profil = utilisateur.getProfil();
        SelectionOptionsDTO options = new SelectionOptionsDTO();

        options.setZoneCodes(profil.getZone() == 1 ?
                utilisateur.getZones().stream().map(Zone::getCode).toList() : clientRepository.findAllUniqueZoneCodes());

        options.setRegionCodes(profil.getRegion() == 1 ?
                utilisateur.getRegions().stream().map(Region::getCode).toList() : clientRepository.findAllUniqueRegionCodes());

        options.setSegmentCodes(profil.getSegment() == 1 ?
                utilisateur.getSegments().stream().map(Segment::getCode).toList() : clientRepository.findAllUniqueSegmentCodes());

        options.setActiviteCodes(profil.getActivite() == 1 ?
                utilisateur.getActivites().stream().map(Activite::getCode).toList() : clientRepository.findAllUniqueActivityCodes());

        options.setMarcheCodes(profil.getMarche() == 1 ?
                utilisateur.getMarches().stream().map(Marche::getCode).toList() : clientRepository.findAllUniqueMarcheCodes());

        options.setAgencyCodes(profil.getAgence() == 1 ?
                utilisateur.getAgences().stream().map(Agence::getCode).toList() : clientRepository.findAllUniqueAgencyCodes());

        options.setCentreAffaireCodes(profil.getCentreAffaire() == 1 ?
                utilisateur.getCentreAffaires().stream().map(CentreAffaire::getCode).toList() : clientRepository.findAllUniqueBusinessCenterCodes());

        return options;
    }
}