package com.yaswanth.Alumni_Bridge.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.io.File;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import com.yaswanth.Alumni_Bridge.entity.Application;
import com.yaswanth.Alumni_Bridge.entity.Job;
import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.service.ApplicationService;
import com.yaswanth.Alumni_Bridge.service.JobService;

@ExtendWith(MockitoExtension.class)
public class JobControllerTest {

    @Mock
    private JobService jobService;

    @Mock
    private ApplicationService appService;

    @InjectMocks
    private JobController jobController;

    private User student;
    private User recruiter;
    private User admin;
    private User outsider;
    private Job job;
    private Application application;

    @BeforeEach
    void setUp() {
        student = new User();
        student.setId(10L);
        student.setName("Student Alice");
        student.setRole("STUDENT");

        recruiter = new User();
        recruiter.setId(20L);
        recruiter.setName("Alumni Recruiter");
        recruiter.setRole("ALUMNI");

        admin = new User();
        admin.setId(1L);
        admin.setName("Admin User");
        admin.setRole("ADMIN");

        outsider = new User();
        outsider.setId(99L);
        outsider.setName("Other User");
        outsider.setRole("STUDENT");

        job = new Job();
        job.setId(100L);
        job.setTitle("Software Engineer");
        job.setCompany("Acme Corp");
        job.setPostedBy(recruiter);

        application = new Application();
        application.setId(500L);
        application.setJob(job);
        application.setUser(student);
        application.setStatus("APPLIED");
        application.setResume("test-resume.pdf");
    }

    private byte[] createMockDocxBytes() throws Exception {
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(baos)) {
            zos.putNextEntry(new java.util.zip.ZipEntry("[Content_Types].xml"));
            zos.write("<Types></Types>".getBytes());
            zos.closeEntry();
            zos.putNextEntry(new java.util.zip.ZipEntry("word/document.xml"));
            zos.write("<document></document>".getBytes());
            zos.closeEntry();
        }
        return baos.toByteArray();
    }

    @Test
    void testApplyJob_PostSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);

        String view = jobController.applyJob(100L, null, session);

        assertEquals("redirect:/my-applications", view);
        verify(appService, times(1)).apply(any(Application.class));
    }

    @Test
    void testApplyJob_DuplicateBeforeUpload_DoesNotSaveFile() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(true);

        MockMultipartFile validPdf = new MockMultipartFile(
            "resumeFile", "resume.pdf", "application/pdf", "%PDF-1.4 test".getBytes()
        );

        String view = jobController.applyJob(100L, validPdf, session);

        assertEquals("redirect:/my-applications", view);
        verify(appService, never()).apply(any());
    }

    @Test
    void testApplyJob_DataIntegrityViolation_HandledGracefully() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);
        doThrow(new org.springframework.dao.DataIntegrityViolationException("Duplicate key"))
            .when(appService).apply(any());

        MockMultipartFile validPdf = new MockMultipartFile(
            "resumeFile", "resume.pdf", "application/pdf", "%PDF-1.4 test".getBytes()
        );

        String view = jobController.applyJob(100L, validPdf, session);

        assertEquals("redirect:/my-applications", view);
    }

    @Test
    void testApplyJob_GeneralPersistenceFailure_CleansUpFileAndRethrows() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);
        doThrow(new RuntimeException("Database connection timeout"))
            .when(appService).apply(any());

        MockMultipartFile validPdf = new MockMultipartFile(
            "resumeFile", "resume.pdf", "application/pdf", "%PDF-1.4 test".getBytes()
        );

        assertThrows(RuntimeException.class, () -> {
            jobController.applyJob(100L, validPdf, session);
        });
    }

    @Test
    void testApplyJob_ValidPdf_Accepted() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);

        MockMultipartFile validPdf = new MockMultipartFile(
            "resumeFile", "valid.pdf", "application/pdf", "%PDF-1.5\nBody".getBytes()
        );

        String view = jobController.applyJob(100L, validPdf, session);

        assertEquals("redirect:/my-applications", view);
        verify(appService, times(1)).apply(any(Application.class));
    }

    @Test
    void testApplyJob_ValidDoc_Accepted() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);

        byte[] docBytes = new byte[] {
            (byte) 0xD0, (byte) 0xCF, (byte) 0x11, (byte) 0xE0,
            (byte) 0xA1, (byte) 0xB1, (byte) 0x1A, (byte) 0xE1,
            0x00, 0x01
        };
        MockMultipartFile validDoc = new MockMultipartFile(
            "resumeFile", "valid.doc", "application/msword", docBytes
        );

        String view = jobController.applyJob(100L, validDoc, session);

        assertEquals("redirect:/my-applications", view);
        verify(appService, times(1)).apply(any(Application.class));
    }

    @Test
    void testApplyJob_ValidDocx_Accepted() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);

        byte[] docxBytes = createMockDocxBytes();
        MockMultipartFile validDocx = new MockMultipartFile(
            "resumeFile", "valid.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", docxBytes
        );

        String view = jobController.applyJob(100L, validDocx, session);

        assertEquals("redirect:/my-applications", view);
        verify(appService, times(1)).apply(any(Application.class));
    }

    @Test
    void testApplyJob_FakePdfRejected() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);

        MockMultipartFile fakePdf = new MockMultipartFile(
            "resumeFile", "fake.pdf", "application/pdf", "Not a real PDF".getBytes()
        );

        String view = jobController.applyJob(100L, fakePdf, session);

        assertEquals("redirect:/jobs/100?error=invalid_resume", view);
        verify(appService, never()).apply(any());
    }

    @Test
    void testApplyJob_EmptyFileWithPdfName_Rejected() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);
        when(appService.alreadyApplied(student, job)).thenReturn(false);

        MockMultipartFile emptyFile = new MockMultipartFile(
            "resumeFile", "empty.pdf", "application/pdf", new byte[0]
        );

        String view = jobController.applyJob(100L, emptyFile, session);

        assertEquals("redirect:/jobs/100?error=invalid_resume", view);
        verify(appService, never()).apply(any());
    }

    @Test
    void testApplyJob_SelfApplyPrevented() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", recruiter); // Recruiter applies to own job

        when(jobService.getJobById(100L)).thenReturn(job);

        String view = jobController.applyJob(100L, null, session);

        assertEquals("redirect:/jobs?error=self_apply", view);
        verify(appService, never()).apply(any());
    }

    @Test
    void testApplyJob_GetFallbackRedirectsWithoutMutating() {
        String view = jobController.applyJobGetFallback(100L);

        assertEquals("redirect:/jobs/100", view);
        verifyNoInteractions(appService);
    }

    @Test
    void testApplyJob_InvalidResumeExtensionRejected() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(jobService.getJobById(100L)).thenReturn(job);

        MockMultipartFile badFile = new MockMultipartFile("resumeFile", "exploit.exe", "application/octet-stream", "evil".getBytes());

        String view = jobController.applyJob(100L, badFile, session);

        assertEquals("redirect:/jobs/100?error=invalid_resume", view);
        verify(appService, never()).apply(any());
    }

    @Test
    void testUpdateApplicationStatus_SuccessByRecruiter() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", recruiter);

        when(appService.getApplicationById(500L)).thenReturn(application);

        String view = jobController.updateApplicationStatus(500L, "SHORTLISTED", 100L, session);

        assertEquals("redirect:/jobs/100/applications", view);
        verify(appService, times(1)).updateStatus(500L, "SHORTLISTED");
    }

    @Test
    void testUpdateApplicationStatus_SuccessByAdmin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", admin);

        when(appService.getApplicationById(500L)).thenReturn(application);

        String view = jobController.updateApplicationStatus(500L, "ACCEPTED", 100L, session);

        assertEquals("redirect:/jobs/100/applications", view);
        verify(appService, times(1)).updateStatus(500L, "ACCEPTED");
    }

    @Test
    void testUpdateApplicationStatus_IdorPrevented_WrongJob() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", recruiter);

        when(appService.getApplicationById(500L)).thenReturn(application);

        // Application belongs to job 100, but request sends jobId 999
        String view = jobController.updateApplicationStatus(500L, "ACCEPTED", 999L, session);

        assertEquals("redirect:/jobs", view);
        verify(appService, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    void testUpdateApplicationStatus_UnauthorizedUserDenied() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", outsider); // Neither owner nor admin

        when(appService.getApplicationById(500L)).thenReturn(application);

        String view = jobController.updateApplicationStatus(500L, "ACCEPTED", 100L, session);

        assertEquals("redirect:/jobs", view);
        verify(appService, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    void testUpdateApplicationStatus_InvalidStatusIgnored() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", recruiter);

        when(appService.getApplicationById(500L)).thenReturn(application);

        String view = jobController.updateApplicationStatus(500L, "HACKED_STATUS", 100L, session);

        assertEquals("redirect:/jobs/100/applications", view);
        verify(appService, never()).updateStatus(anyLong(), eq("HACKED_STATUS"));
    }

    @Test
    void testDownloadResume_Unauthenticated() {
        MockHttpSession session = new MockHttpSession(); // No loggedUser

        ResponseEntity<?> response = jobController.downloadResume("resume.pdf", session);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void testDownloadResume_PathTraversalBlocked() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        ResponseEntity<?> response1 = jobController.downloadResume("../secret.txt", session);
        assertEquals(HttpStatus.BAD_REQUEST, response1.getStatusCode());

        ResponseEntity<?> response2 = jobController.downloadResume("dir/sub.pdf", session);
        assertEquals(HttpStatus.BAD_REQUEST, response2.getStatusCode());
    }

    @Test
    void testDownloadResume_AccessDeniedForThirdParty() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", outsider); // Not applicant, recruiter, or admin

        when(appService.getApplicationByResume("test-resume.pdf")).thenReturn(application);

        ResponseEntity<?> response = jobController.downloadResume("test-resume.pdf", session);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void testDownloadResume_ApplicantAllowed_FileNotFoundReturns404() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student); // Is the applicant

        when(appService.getApplicationByResume("test-resume.pdf")).thenReturn(application);

        // Resume not physically on disk
        ResponseEntity<?> response = jobController.downloadResume("test-resume.pdf", session);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testDownloadResume_RecruiterAllowed_FileNotFoundReturns404() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", recruiter); // Is the job poster

        when(appService.getApplicationByResume("test-resume.pdf")).thenReturn(application);

        // Resume authorized for recruiter, proceeds to disk check (404 because file not physically created)
        ResponseEntity<?> response = jobController.downloadResume("test-resume.pdf", session);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testDownloadResume_AdminAllowed_FileNotFoundReturns404() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", admin); // Is admin

        when(appService.getApplicationByResume("test-resume.pdf")).thenReturn(application);

        // Resume authorized for admin, proceeds to disk check (404 because file not physically created)
        ResponseEntity<?> response = jobController.downloadResume("test-resume.pdf", session);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testDownloadResumeByAppId_DelegatesCorrectly() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(appService.getApplicationById(500L)).thenReturn(application);
        when(appService.getApplicationByResume("test-resume.pdf")).thenReturn(application);

        ResponseEntity<?> response = jobController.downloadResumeByAppId(500L, session);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode()); // file not on disk
    }

    @Test
    void testDownloadResumeByAppId_NotFoundWhenAppMissingOrNoResume() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", student);

        when(appService.getApplicationById(999L)).thenReturn(null);

        ResponseEntity<?> response = jobController.downloadResumeByAppId(999L, session);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
