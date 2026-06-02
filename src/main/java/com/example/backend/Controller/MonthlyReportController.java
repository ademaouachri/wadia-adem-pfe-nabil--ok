package com.example.backend.Controller;

import com.example.backend.Service.MonthlyReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // Évite les blocages Cross-Origin (CORS) avec le frontend Angular
@Slf4j // Pour tracer l'activité dans la console
public class MonthlyReportController {

    private final MonthlyReportService monthlyReportService;

    /**
     * 1. EXPORT / TÉLÉCHARGEMENT DIRECT
     * Force le téléchargement immédiat du fichier PDF (Attachment)
     */
    @GetMapping("/monthly-pdf")
    public ResponseEntity<byte[]> downloadMonthlyPdfS001() {
        log.info("📥 [Controller] Demande d'exportation/téléchargement du rapport mensuel S001");

        try {
            byte[] pdfContents = monthlyReportService.generateMonthlyReportPdfS001();

            if (pdfContents == null || pdfContents.length == 0) {
                log.error("❌ [Controller] Impossible de télécharger : Le flux de bytes est vide.");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            }

            String fileName = "Rapport_Mensuel_S001_" + LocalDate.now() + ".pdf";

            log.info("✅ [Controller] Fichier prêt pour le téléchargement : {}. Taille: {} bytes", fileName, pdfContents.length);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .header("Structure-Code", "S001") // Flag métier pour la structure globale
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdfContents);

        } catch (Exception e) {
            log.error("❌ [Controller] Erreur durant le téléchargement du PDF : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 2. 🆕 APERÇU EN LIGNE (VIEW)
     * Permet d'ouvrir et visualiser le rapport directement dans le navigateur (Inline)
     */
    @GetMapping("/view-pdf")
    public ResponseEntity<byte[]> viewMonthlyPdfInBrowser() {
        log.info("🖥️ [Controller] Demande de visualisation en ligne (Aperçu) du rapport PDF S001");

        try {
            byte[] pdfContents = monthlyReportService.generateMonthlyReportPdfS001();

            if (pdfContents == null || pdfContents.length == 0) {
                log.error("❌ [Controller] Impossible d'afficher l'aperçu : Le flux de bytes est vide.");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);

            // Fixation stricte du mode inline pour forcer l'affichage sur Chrome/Edge/Firefox
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=Rapport_S001.pdf");

            // Sécurité anti-cache pour toujours afficher les dernières données de recouvrement
            headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            log.info("✅ [Controller] Rendu du PDF envoyé avec succès au navigateur. Taille: {} bytes", pdfContents.length);
            return new ResponseEntity<>(pdfContents, headers, HttpStatus.OK);

        } catch (Exception e) {
            log.error("❌ [Controller] Erreur lors de la génération de l'aperçu PDF : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}