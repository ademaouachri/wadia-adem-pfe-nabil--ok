package com.example.backend.DTO;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SelectionOptionsDTO {
    // تغيير النوع من Entity إلى List<String> لنرجع الـ Codes فقط
    private List<String> zoneCodes;
    private List<String> regionCodes;
    private List<String> segmentCodes;
    private List<String> activiteCodes;
    private List<String> marcheCodes;
    private List<String> agencyCodes;
    private List<String> centreAffaireCodes;
}