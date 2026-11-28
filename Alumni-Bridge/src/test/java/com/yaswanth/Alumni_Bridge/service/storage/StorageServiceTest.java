package com.yaswanth.Alumni_Bridge.service.storage;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

public class StorageServiceTest {

    private StorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new LocalStorageServiceImpl();
    }

    @Test
    @DisplayName("Path traversal attempts in resolveResumeFile return null")
    void testPathTraversalRejected() {
        assertNull(storageService.resolveResumeFile("../secret.txt"));
        assertNull(storageService.resolveResumeFile("../../etc/passwd"));
        assertNull(storageService.resolveResumeFile("..\\Windows\\System32\\cmd.exe"));
        assertNull(storageService.resolveResumeFile(null));
        assertNull(storageService.resolveResumeFile("   "));
        assertNull(storageService.resolveResumeFile("resumes/nested.pdf"));
    }

    @Test
    @DisplayName("Non-existent resume returns null safely")
    void testNonExistentResumeReturnsNull() {
        assertNull(storageService.resolveResumeFile("00000000-0000-0000-0000-000000000000.pdf"));
    }

    @Test
    @DisplayName("storeResume creates file and deleteFile cleans it up")
    void testStoreAndCleanupResume() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "resumeFile",
            "candidate.pdf",
            "application/pdf",
            "%PDF-1.4 test content".getBytes()
        );

        String storedName = storageService.storeResume(file, "pdf");
        assertNotNull(storedName);
        assertTrue(storedName.endsWith(".pdf"));

        File resolved = storageService.resolveResumeFile(storedName);
        assertNotNull(resolved);
        assertTrue(resolved.exists());

        boolean deleted = storageService.deleteFile(resolved);
        assertTrue(deleted);
        assertFalse(resolved.exists());
    }

    @Test
    @DisplayName("storeProfileImage creates file and deleteFile cleans it up")
    void testStoreAndCleanupProfileImage() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "image",
            "photo.jpg",
            "image/jpeg",
            "fake-image-bytes".getBytes()
        );

        String storedName = storageService.storeProfileImage(file, "jpg");
        assertNotNull(storedName);
        assertTrue(storedName.endsWith(".jpg"));

        // Cleanup
        File created = new File(System.getProperty("user.dir") + "/uploads/" + storedName);
        if (created.exists()) {
            storageService.deleteFile(created);
        }
    }
}
