package com.example.backend.DTO;

import lombok.Data;
import java.util.Set;

@Data
public class UtilisateurResponseDTO {
    // البيانات الشخصية
    private String matricule;
    private String nom;
    private String prenom;
    private String email;

    // بيانات البروفايل (بقيت ككائن لأنها تحتوي على عدة تفاصيل مرتبطة ببعضها)
    private ProfilDTO profil;

    // العلاقات (الآن ترجع قائمة من النصوص "الكود" فقط)
    private Set<String> paliers;
    private Set<String> zones;
    private Set<String> regions;
    private Set<String> activites;
    private Set<String> centreAffaires;
    private Set<String> marches;
    private Set<String> segments;
    private Set<String> agences;

    // كلاس البروفايل (للعرض)
    @Data
    public static class ProfilDTO {
        private String id;
        private String libelle;
        private String codeProfil;
        private String structure;
    }
}