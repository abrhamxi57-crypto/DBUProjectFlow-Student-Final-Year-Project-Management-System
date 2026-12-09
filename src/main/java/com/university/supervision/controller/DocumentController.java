package com.university.supervision.controller;

import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.DocumentStorageService;
import com.university.supervision.service.PlagiarismService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class DocumentController {

    private final DocumentStorageService documentStorageService;
    private final PlagiarismService plagiarismService;

    public DocumentController(DocumentStorageService documentStorageService, PlagiarismService plagiarismService) {
        this.documentStorageService = documentStorageService;
        this.plagiarismService = plagiarismService;
    }

    @GetMapping("/documents/download/{versionId}")
    public ResponseEntity<Resource> downloadDocumentVersion(@PathVariable Long versionId,
                                                            @AuthenticationPrincipal CustomUserDetails user) {
        DocumentStorageService.DownloadedFile file = documentStorageService.loadDocumentVersion(versionId, user);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.originalFilename() + "\"")
                .body(file.resource());
    }

    @GetMapping("/plagiarism/report/{checkId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_HEAD', 'ADVISOR')")
    public ResponseEntity<Resource> downloadPlagiarismReport(@PathVariable Long checkId) {
        DocumentStorageService.DownloadedFile file = plagiarismService.loadReportFile(checkId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.originalFilename() + "\"")
                .body(file.resource());
    }
}
