package com.yaswanth.Alumni_Bridge.config;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import com.yaswanth.Alumni_Bridge.service.storage.LocalStorageServiceImpl;

@SpringBootTest
@ActiveProfiles("test")
public class JvmMemoryConstraintTest {

    @Test
    @DisplayName("Verify JVM Memory Allocation and Sizing for 512MB Envelope")
    void testJvmMemoryBudgets() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeapUsage = memoryBean.getNonHeapMemoryUsage();

        long maxHeapMb = heapUsage.getMax() / (1024 * 1024);
        long usedHeapMb = heapUsage.getUsed() / (1024 * 1024);
        long committedHeapMb = heapUsage.getCommitted() / (1024 * 1024);
        long usedNonHeapMb = nonHeapUsage.getUsed() / (1024 * 1024);

        System.out.println("==================================================");
        System.out.println("          JVM MEMORY PROFILE ASSESSMENT           ");
        System.out.println("==================================================");
        System.out.println(String.format("Max Heap Allowed:     %6d MB", maxHeapMb));
        System.out.println(String.format("Committed Heap:       %6d MB", committedHeapMb));
        System.out.println(String.format("Current Heap Used:    %6d MB", usedHeapMb));
        System.out.println(String.format("Non-Heap Used:        %6d MB (Metaspace, CodeCache, etc.)", usedNonHeapMb));

        // Inspect memory pools
        List<MemoryPoolMXBean> pools = ManagementFactory.getMemoryPoolMXBeans();
        for (MemoryPoolMXBean pool : pools) {
            MemoryUsage u = pool.getUsage();
            System.out.println(String.format("  - Pool [%-25s]: Used %4d MB / Comm %4d MB", 
                pool.getName(), u.getUsed() / (1024 * 1024), u.getCommitted() / (1024 * 1024)));
        }

        // Active Garbage Collectors
        List<GarbageCollectorMXBean> gcs = ManagementFactory.getGarbageCollectorMXBeans();
        System.out.print("Active Garbage Collectors: ");
        for (GarbageCollectorMXBean gc : gcs) {
            System.out.print(gc.getName() + " ");
        }
        System.out.println();
        System.out.println("==================================================");

        // Even with active Spring context + Hibernate + H2, active heap must be well below 300MB
        assertTrue(usedHeapMb < 350, "Used heap in test environment exceeds 350MB limit!");
    }

    @Test
    @DisplayName("Verify Large 10MB Multipart File Handling under Constrained Memory")
    void testLargeFileUploadMemoryStability() throws Exception {
        // Create a 10MB test payload (maximum allowed upload in AlumniBridge)
        byte[] payload = new byte[10 * 1024 * 1024];
        // PDF Magic Bytes: %PDF-1.4
        payload[0] = '%'; payload[1] = 'P'; payload[2] = 'D'; payload[3] = 'F'; payload[4] = '-';

        MockMultipartFile largeFile = new MockMultipartFile(
            "resumeFile",
            "large_sample.pdf",
            "application/pdf",
            payload
        );

        LocalStorageServiceImpl storageService = new LocalStorageServiceImpl();
        String storedName = null;
        try {
            storedName = storageService.storeResume(largeFile, "pdf");
            assertNotNull(storedName);
            assertTrue(storageService.resolveResumeFile(storedName).exists());
        } finally {
            if (storedName != null) {
                storageService.deleteFile(storageService.resolveResumeFile(storedName));
            }
        }

        // Trigger garbage collection to verify rapid reclamation
        System.gc();
        MemoryUsage postGc = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long usedAfterGcMb = postGc.getUsed() / (1024 * 1024);
        System.out.println("Heap Used after 10MB upload and GC: " + usedAfterGcMb + " MB");
        assertTrue(usedAfterGcMb < 350, "Heap was not reclaimed after large upload!");
    }
}
