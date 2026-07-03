package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "id",
        "certificateCode",
        "studentId",
        "studentName",
        "courseId",
        "courseTitle",
        "issuedAt"
})
public class CertificateResponse {

    private Long id;

    private String certificateCode;

    private Long studentId;

    private String studentName;

    private Long courseId;

    private String courseTitle;

    private LocalDateTime issuedAt;
}