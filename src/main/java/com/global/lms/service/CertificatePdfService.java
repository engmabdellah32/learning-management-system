package com.global.lms.service;

import com.global.lms.entity.Certificate;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class CertificatePdfService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMMM yyyy");

    public byte[] generateCertificatePdf(Certificate certificate) {
        String html = buildCertificateHtml(certificate);

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(outputStream);
            builder.run();

            return outputStream.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate certificate PDF", ex);
        }
    }

    private String buildCertificateHtml(Certificate certificate) {
        String template = loadCertificateTemplate();

        return template
                .replace("{{studentName}}", escapeHtml(certificate.getStudent().getFullName()))
                .replace("{{courseTitle}}", escapeHtml(certificate.getCourse().getTitle()))
                .replace("{{issuedAt}}", certificate.getIssuedAt().format(DATE_FORMATTER))
                .replace("{{certificateCode}}", escapeHtml(certificate.getCertificateCode()));
    }

    private String loadCertificateTemplate() {
        try {
            ClassPathResource resource =
                    new ClassPathResource("templates/certificate-template.html");

            return new String(
                    resource.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );
        } catch (Exception ex) {
            throw new RuntimeException("Failed to load certificate template", ex);
        }
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}