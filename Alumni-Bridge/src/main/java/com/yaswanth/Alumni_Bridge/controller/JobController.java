package com.yaswanth.Alumni_Bridge.controller;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.yaswanth.Alumni_Bridge.entity.*;
import com.yaswanth.Alumni_Bridge.service.*;

import jakarta.servlet.http.HttpSession;

@Controller
public class JobController {

	@Autowired
	private JobService jobService;

	@Autowired
	private ApplicationService appService;

	// VIEW JOBS (Batch-preloads applied status to eliminate N+1 queries)
	@GetMapping("/jobs")
	public String viewJobs(@RequestParam(required = false) String error, Model model, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return "redirect:/login";
		}

		List<Job> jobs = jobService.getAllJobs();
		model.addAttribute("jobs", jobs);

		// Preload applied job IDs to avoid N+1 query loop
		Set<Long> appliedJobIds = appService.getUserApplications(user).stream()
				.filter(a -> a.getJob() != null)
				.map(a -> a.getJob().getId())
				.collect(Collectors.toSet());
		model.addAttribute("appliedJobIds", appliedJobIds);

		if ("self_apply".equals(error)) {
			model.addAttribute("errorMessage", "You cannot apply to a job that you posted.");
		}

		return "jobs";
	}

	// VIEW JOB DETAILS
	@GetMapping("/jobs/{id}")
	public String viewJobDetails(@PathVariable Long id,
								 @RequestParam(required = false) String error,
								 Model model, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return "redirect:/login";
		}

		Job job = jobService.getJobById(id);
		if (job == null) {
			return "redirect:/jobs";
		}

		boolean isApplied = appService.alreadyApplied(user, job);
		boolean isOwner = job.getPostedBy() != null && (job.getPostedBy().getId().equals(user.getId()) || "ADMIN".equals(user.getRole()));

		model.addAttribute("job", job);
		model.addAttribute("isApplied", isApplied);
		model.addAttribute("isOwner", isOwner);

		if ("invalid_resume".equals(error)) {
			model.addAttribute("errorMessage", "Only PDF, DOC, and DOCX resume files are supported.");
		} else if ("resume_too_large".equals(error)) {
			model.addAttribute("errorMessage", "Resume file must not exceed 10MB.");
		} else if ("upload_failed".equals(error)) {
			model.addAttribute("errorMessage", "Failed to upload resume file. Please try again.");
		}

		return "job-details";
	}

	// POST JOB PAGE
	@GetMapping("/post-job")
	public String createJobPage(Model model, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null || (!"ALUMNI".equals(user.getRole()) && !"ADMIN".equals(user.getRole()))) {
			return "redirect:/jobs";
		}

		model.addAttribute("job", new Job());
		return "post-job";
	}

	// SAVE JOB
	@PostMapping("/save-job")
	public String saveJob(@ModelAttribute Job job, HttpSession session, Model model) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null || (!"ALUMNI".equals(user.getRole()) && !"ADMIN".equals(user.getRole()))) {
			return "redirect:/jobs";
		}

		if (job.getTitle() == null || job.getTitle().trim().isEmpty() ||
			job.getCompany() == null || job.getCompany().trim().isEmpty()) {
			model.addAttribute("job", job);
			model.addAttribute("error", "Job title and company name are required.");
			return "post-job";
		}

		job.setPostedBy(user);
		jobService.saveJob(job);

		return "redirect:/jobs";
	}

	// HELPER: Validate document magic bytes / signatures for PDF, DOC, DOCX
	private boolean isValidDocumentContent(MultipartFile file, String ext) {
		if (file == null || file.isEmpty() || ext == null) {
			return false;
		}
		try {
			byte[] header = new byte[8];
			int read;
			try (InputStream is = file.getInputStream()) {
				read = is.readNBytes(header, 0, 8);
			}

			if ("pdf".equalsIgnoreCase(ext)) {
				// %PDF- (0x25, 0x50, 0x44, 0x46, 0x2D)
				if (read < 5) return false;
				return header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44
					&& header[3] == 0x46 && header[4] == 0x2D;
			} else if ("doc".equalsIgnoreCase(ext)) {
				// OLE CFB header: D0 CF 11 E0 A1 B1 1A E1
				if (read < 8) return false;
				return (header[0] & 0xFF) == 0xD0 && (header[1] & 0xFF) == 0xCF
					&& (header[2] & 0xFF) == 0x11 && (header[3] & 0xFF) == 0xE0
					&& (header[4] & 0xFF) == 0xA1 && (header[5] & 0xFF) == 0xB1
					&& (header[6] & 0xFF) == 0x1A && (header[7] & 0xFF) == 0xE1;
			} else if ("docx".equalsIgnoreCase(ext)) {
				// ZIP header: PK\x03\x04
				if (read < 4) return false;
				if ((header[0] & 0xFF) != 0x50 || (header[1] & 0xFF) != 0x4B
					|| (header[2] & 0xFF) != 0x03 || (header[3] & 0xFF) != 0x04) {
					return false;
				}
				boolean hasContentTypes = false;
				boolean hasWordDoc = false;
				try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
					ZipEntry entry;
					int count = 0;
					while ((entry = zis.getNextEntry()) != null && count++ < 1000) {
						String name = entry.getName();
						if ("[Content_Types].xml".equalsIgnoreCase(name)) {
							hasContentTypes = true;
						} else if ("word/document.xml".equalsIgnoreCase(name)) {
							hasWordDoc = true;
						}
						if (hasContentTypes && hasWordDoc) {
							return true;
						}
					}
				}
				return hasContentTypes && hasWordDoc;
			}
		} catch (Exception e) {
			return false;
		}
		return false;
	}

	// HELPER: Safely delete uploaded file from disk if persistence fails
	private void cleanupUploadedFile(File file) {
		if (file != null && file.exists()) {
			try {
				file.delete();
			} catch (Exception ignored) {
			}
		}
	}

	// APPLY JOB - POST only with validation and error reporting
	@PostMapping("/apply/{jobId}")
	public String applyJob(@PathVariable Long jobId,
			@RequestParam(value = "resumeFile", required = false) MultipartFile resumeFile,
			HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return "redirect:/login";
		}

		Job job = jobService.getJobById(jobId);
		if (job == null) {
			return "redirect:/jobs";
		}

		// Prevent job poster from applying to own job
		if (job.getPostedBy() != null && job.getPostedBy().getId().equals(user.getId())) {
			return "redirect:/jobs?error=self_apply";
		}

		// Prevent duplicate application BEFORE uploading any resume file
		if (appService.alreadyApplied(user, job)) {
			return "redirect:/my-applications";
		}

		// Validate attached resume if provided
		String uploadedResumeName = null;
		File savedFile = null;
		if (resumeFile != null && ((resumeFile.getOriginalFilename() != null && !resumeFile.getOriginalFilename().isBlank()) || !resumeFile.isEmpty())) {
			if (resumeFile.isEmpty()) {
				return "redirect:/jobs/" + jobId + "?error=invalid_resume";
			}

			String origName = resumeFile.getOriginalFilename();
			String ext = "";
			if (origName != null && origName.contains(".")) {
				ext = origName.substring(origName.lastIndexOf(".") + 1).toLowerCase();
			}

			List<String> allowedExtensions = List.of("pdf", "doc", "docx");
			if (!allowedExtensions.contains(ext) || !isValidDocumentContent(resumeFile, ext)) {
				return "redirect:/jobs/" + jobId + "?error=invalid_resume";
			}

			if (resumeFile.getSize() > 10 * 1024 * 1024) {
				return "redirect:/jobs/" + jobId + "?error=resume_too_large";
			}

			try {
				String uploadDir = System.getProperty("user.dir") + "/uploads/resumes/";
				File uploadPath = new File(uploadDir);
				if (!uploadPath.exists()) {
					uploadPath.mkdirs();
				}

				uploadedResumeName = UUID.randomUUID().toString() + "." + ext;
				savedFile = new File(uploadPath, uploadedResumeName);
				resumeFile.transferTo(savedFile);
			} catch (Exception e) {
				return "redirect:/jobs/" + jobId + "?error=upload_failed";
			}
		}

		Application app = new Application();
		app.setJob(job);
		app.setUser(user);
		app.setStatus("APPLIED");
		app.setAppliedDate(LocalDate.now().toString());
		if (uploadedResumeName != null) {
			app.setResume(uploadedResumeName);
		}

		try {
			appService.apply(app);
		} catch (DataIntegrityViolationException dive) {
			// Clean up uploaded resume file from disk upon concurrent duplicate submission
			cleanupUploadedFile(savedFile);
			return "redirect:/my-applications";
		} catch (Exception e) {
			// Clean up orphan file if persistence fails with unexpected error, then re-throw so exception is not hidden
			cleanupUploadedFile(savedFile);
			throw e;
		}

		return "redirect:/my-applications";
	}

	// Safe GET fallback for /apply/{jobId} to prevent accidental state changes
	@GetMapping("/apply/{jobId}")
	public String applyJobGetFallback(@PathVariable Long jobId) {
		return "redirect:/jobs/" + jobId;
	}

	// RECRUITER APPLICANT REVIEW PORTAL
	@GetMapping("/jobs/{id}/applications")
	public String viewJobApplicants(@PathVariable Long id, Model model, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return "redirect:/login";
		}

		Job job = jobService.getJobById(id);
		if (job == null) {
			return "redirect:/jobs";
		}

		// Only job poster or admin can review applicants
		if (job.getPostedBy() == null || (!job.getPostedBy().getId().equals(user.getId()) && !"ADMIN".equals(user.getRole()))) {
			return "redirect:/jobs";
		}

		List<Application> applications = appService.getApplicationsByJob(job);
		model.addAttribute("job", job);
		model.addAttribute("applications", applications);

		return "job-applicants";
	}

	// UPDATE APPLICATION STATUS with strict IDOR prevention and status validation
	@PostMapping("/jobs/application/{id}/status")
	public String updateApplicationStatus(@PathVariable Long id, 
										  @RequestParam String status,
										  @RequestParam Long jobId,
										  HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return "redirect:/login";
		}

		Application app = appService.getApplicationById(id);
		if (app == null) {
			return "redirect:/jobs";
		}

		// Ensure application belongs to the specified job
		if (app.getJob() == null || !app.getJob().getId().equals(jobId)) {
			return "redirect:/jobs";
		}

		// Only job owner or admin can update application status
		boolean isAdmin = "ADMIN".equals(user.getRole());
		boolean isOwner = app.getJob().getPostedBy() != null && app.getJob().getPostedBy().getId().equals(user.getId());
		if (!isAdmin && !isOwner) {
			return "redirect:/jobs";
		}

		// Validate status whitelist
		Set<String> validStatuses = Set.of("APPLIED", "IN_REVIEW", "SHORTLISTED", "ACCEPTED", "REJECTED");
		String cleanStatus = status != null ? status.trim().toUpperCase() : "";
		if (validStatuses.contains(cleanStatus)) {
			appService.updateStatus(id, cleanStatus);
		}

		return "redirect:/jobs/" + jobId + "/applications";
	}

	// HELPER: Resolve resume file from disk safely with canonical path verification
	private File resolveResumeFile(String fileName) {
		if (fileName == null || fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
			return null;
		}

		String[] baseDirs = {
			"/app/uploads/resumes",
			System.getProperty("user.dir") + "/uploads/resumes",
			System.getProperty("user.dir") + "/Alumni-Bridge/uploads/resumes",
			"./uploads/resumes",
			"./Alumni-Bridge/uploads/resumes"
		};

		for (String dirPath : baseDirs) {
			File baseDir = new File(dirPath);
			if (!baseDir.exists() || !baseDir.isDirectory()) {
				continue;
			}
			try {
				File candidate = new File(baseDir, fileName);
				Path canonicalCandidate = candidate.getCanonicalFile().toPath();
				Path canonicalBaseDir = baseDir.getCanonicalFile().toPath();

				if (canonicalCandidate.startsWith(canonicalBaseDir) && candidate.exists() && candidate.isFile()) {
					return candidate;
				}
			} catch (Exception e) {
				// Ignore and check next path
			}
		}
		return null;
	}

	// SECURE RESUME DOWNLOAD by filename
	@GetMapping("/uploads/resumes/{fileName:.+}")
	@ResponseBody
	public ResponseEntity<?> downloadResume(@PathVariable String fileName, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
		}

		if (fileName == null || fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid filename");
		}

		Application app = appService.getApplicationByResume(fileName);
		if (app == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Application not found");
		}

		boolean isApplicant = app.getUser() != null && app.getUser().getId().equals(user.getId());
		boolean isRecruiter = app.getJob() != null && app.getJob().getPostedBy() != null && app.getJob().getPostedBy().getId().equals(user.getId());
		boolean isAdmin = "ADMIN".equals(user.getRole());

		if (!isApplicant && !isRecruiter && !isAdmin) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
		}

		File file = resolveResumeFile(fileName);
		if (file == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Resume file not found on disk");
		}

		try {
			Resource resource = new UrlResource(file.toURI());
			String contentType = "application/pdf";
			if (fileName.toLowerCase().endsWith(".docx")) {
				contentType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
			} else if (fileName.toLowerCase().endsWith(".doc")) {
				contentType = "application/msword";
			}

			return ResponseEntity.ok()
					.contentType(MediaType.parseMediaType(contentType))
					.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
					.header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
					.body(resource);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
		}
	}

	// SECURE RESUME DOWNLOAD by application ID
	@GetMapping("/applications/{id}/resume")
	@ResponseBody
	public ResponseEntity<?> downloadResumeByAppId(@PathVariable Long id, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
		}

		Application app = appService.getApplicationById(id);
		if (app == null || app.getResume() == null || app.getResume().isBlank()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Resume not found");
		}

		return downloadResume(app.getResume(), session);
	}

	// MY APPLICATIONS
	@GetMapping("/my-applications")
	public String myApplications(Model model, HttpSession session) {
		User user = (User) session.getAttribute("loggedUser");
		if (user == null) {
			return "redirect:/login";
		}

		model.addAttribute("apps", appService.getUserApplications(user));
		return "my-applications";
	}
}
