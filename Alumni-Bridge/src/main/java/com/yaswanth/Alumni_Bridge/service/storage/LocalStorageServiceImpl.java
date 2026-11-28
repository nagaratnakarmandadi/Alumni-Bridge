package com.yaswanth.Alumni_Bridge.service.storage;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class LocalStorageServiceImpl implements StorageService {

    private static final String[] RESUME_SEARCH_PATHS = {
        "/app/uploads/resumes",
        System.getProperty("user.dir") + "/uploads/resumes",
        System.getProperty("user.dir") + "/Alumni-Bridge/uploads/resumes",
        "./uploads/resumes",
        "./Alumni-Bridge/uploads/resumes"
    };

    private static final String[] PROFILE_SEARCH_PATHS = {
        "/app/uploads",
        System.getProperty("user.dir") + "/uploads",
        System.getProperty("user.dir") + "/Alumni-Bridge/uploads",
        "./uploads",
        "./Alumni-Bridge/uploads"
    };

    private File getPrimaryResumeDir() {
        String uploadDir = System.getProperty("user.dir") + "/uploads/resumes/";
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private File getPrimaryProfileDir() {
        String uploadDir = System.getProperty("user.dir") + "/uploads/";
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    @Override
    public String storeResume(MultipartFile file, String extension) throws IOException {
        String fileName = UUID.randomUUID().toString() + "." + extension.toLowerCase();
        File targetFile = new File(getPrimaryResumeDir(), fileName);
        file.transferTo(targetFile);
        return fileName;
    }

    @Override
    public String storeProfileImage(MultipartFile file, String extension) throws IOException {
        String fileName = UUID.randomUUID().toString() + "." + extension.toLowerCase();
        File targetFile = new File(getPrimaryProfileDir(), fileName);
        file.transferTo(targetFile);
        return fileName;
    }

    @Override
    public File resolveResumeFile(String fileName) {
        if (fileName == null || fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return null;
        }

        for (String dirPath : RESUME_SEARCH_PATHS) {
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
                // Ignore and try next path
            }
        }
        return null;
    }

    @Override
    public Resource loadResumeAsResource(String fileName) throws IOException {
        File file = resolveResumeFile(fileName);
        if (file == null || !file.exists()) {
            return null;
        }
        return new FileSystemResource(file);
    }

    @Override
    public boolean deleteFile(File file) {
        if (file != null && file.exists()) {
            try {
                return file.delete();
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    @Override
    public boolean exists(File file) {
        return file != null && file.exists() && file.isFile();
    }
}
