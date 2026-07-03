package com.global.lms.controller;

import com.global.lms.dto.CertificateResponse;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/student/certificates")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Certificates", description = "Certificates Management APIs")
public class CertificateController {

    private final CertificateService certificateService;

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get All My Certificates as a Student")
    public List<CertificateResponse> getMyCertificates(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return certificateService.getMyCertificates(currentUser);
    }

    @GetMapping("/courses/{courseId}")
    @Operation(summary = "Get My Course Certificate as a Student")
    @PreAuthorize("hasRole('STUDENT')")
    public CertificateResponse getMyCourseCertificate(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return certificateService.getMyCourseCertificate(courseId, currentUser);
    }

    @GetMapping("/{certificateId}/download")
    @Operation(summary = "Download My Course Certificate as a Student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<byte[]> downloadMyCertificatePdf(
            @PathVariable Long certificateId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        byte[] pdf = certificateService.downloadMyCertificatePdf(certificateId, currentUser);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=certificate-" + certificateId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}