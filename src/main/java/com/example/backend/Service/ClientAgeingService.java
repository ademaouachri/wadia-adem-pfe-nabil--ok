package com.example.backend.Service;

import com.example.backend.Model.Client;
import com.example.backend.Model.Parameter;
import com.example.backend.Repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClientAgeingService {

    private final ClientRepository clientRepository;
    private final ParameterService parameterService;

    // التحديث اليومي عند منتصف الليل
    @Scheduled(cron = "0 0 0 * * ?")
    @Transactional
    public void updateDailyClientAgeing() {
        log.info("▶️ بداية التحديث اليومي للعملاء...");

        // 1. جلب البارامترات
        Parameter amiableIMP = parameterService.getByCodeAndType("phase amiable", "IMP");
        Parameter amiableSDB = parameterService.getByCodeAndType("phase amiable", "SDB");
        Parameter commIMP = parameterService.getByCodeAndType("phase commerciale", "IMP");
        Parameter commSDB = parameterService.getByCodeAndType("phase commerciale", "SDB");

        // 2. جلب جميع العملاء
        List<Client> clients = clientRepository.findAll();

        for (Client client : clients) {

            // 3. منع التحديث إذا كان العميل مقفلاً (CONTACT_FLAG = Y)
            if ("Y".equalsIgnoreCase(client.getContactFlag())) {
                log.debug("🔒 العميل {} مقفل (Flag Y)، تم تخطي التحديث.", client.getCli());
                continue;
            }

            // 4. تصفير الأيام إذا لم توجد مبالغ متبقية
            if (client.getTotalImpayeAmount().signum() <= 0 && client.getTotalSdbAmount().signum() <= 0) {
                client.setTotalDaysImpaye(0L);
                client.setTotalDaysSdb(0L);
                continue;
            }

            // 5. زيادة عدد أيام التأخير
            if (client.getTotalImpayeAmount().signum() > 0) {
                client.setTotalDaysImpaye(client.getTotalDaysImpaye() + 1);
            }
            if (client.getTotalSdbAmount().signum() > 0) {
                client.setTotalDaysSdb(client.getTotalDaysSdb() + 1);
            }

            // 6. إعادة حساب الـ Structure بناءً على الأيام
            long daysSdb = client.getTotalDaysSdb();
            long daysImpaye = client.getTotalDaysImpaye();

            if (daysSdb > 0) {
                if (checkRange(daysSdb, amiableSDB)) client.setStructure("S003");
                else if (checkRange(daysSdb, commSDB)) client.setStructure("S002");
            } else {
                if (checkRange(daysImpaye, amiableIMP)) client.setStructure("S003");
                else if (checkRange(daysImpaye, commIMP)) client.setStructure("S002");
            }
        }

        // 7. حفظ التحديثات
        clientRepository.saveAll(clients);
        log.info("✅ تم تحديث الـ Structures للعملاء غير المقفلين بنجاح.");
    }

    private boolean checkRange(long days, Parameter param) {
        return param != null && days >= param.getJourDebut() && days <= param.getJourFin();
    }
}