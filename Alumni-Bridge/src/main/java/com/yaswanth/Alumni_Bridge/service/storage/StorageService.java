package com.yaswanth.Alumni_Bridge.service.storage;

import java.io.File;
import java.io.IOException;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /**
     * Stores an applicant resume file securely.
     *
     * @param file the uploaded multipart file
     * @param extension the validated file extension (e.g. "pdf", "docx")
     * @return the generated unique filename
     * @throws IOException if storage fails
     */
    String storeResume(MultipartFile file, String extension) throws IOException;

    /**
     * Stores a user profile picture securely.
     *
     * @param file the uploaded multipart file
     * @param extension the validated file extension (e.g. "jpg", "png")
     * @return the generated unique filename
     * @throws IOException if storage fails
     */
    String storeProfileImage(MultipartFile file, String extension) throws IOException;

    /**
     * Resolves a resume file safely on disk with canonical path checks.
     *
     * @param fileName the unique resume filename
     * @return the canonical File if found and within allowed boundaries, or null
     */
    File resolveResumeFile(String fileName);

    /**
     * Loads a resume as a Spring Resource for downloading.
     *
     * @param fileName the unique resume filename
     * @return the Resource or null if not found
     * @throws IOException if resource resolution fails
     */
    Resource loadResumeAsResource(String fileName) throws IOException;

    /**
     * Safely deletes a file from storage.
     *
     * @param file the file to delete
     * @return true if deleted, false otherwise
     */
    boolean deleteFile(File file);

    /**
     * Checks if a file exists.
     *
     * @param file the file to inspect
     * @return true if exists and is a regular file
     */
    boolean exists(File file);
}
