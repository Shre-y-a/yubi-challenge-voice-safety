package com.yubi.voiceaudit;

import com.yubi.voiceaudit.service.AuditBatchService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class VoiceAuditApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoiceAuditApplication.class, args);
    }

    @Bean
    CommandLineRunner runStartupBenchmark(
            AuditBatchService auditBatchService,
            @Value("${audit.batch.size:100000}") int batchSize) {
        return args -> {
            if (batchSize > 0) {
                auditBatchService.runBatchAudit(batchSize);
            }
        };
    }
}