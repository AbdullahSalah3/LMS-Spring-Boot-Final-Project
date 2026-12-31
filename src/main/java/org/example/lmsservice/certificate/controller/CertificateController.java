package org.example.lmsservice.certificate.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.certificate.dto.CertificateVerificationResponse;
import org.example.lmsservice.certificate.service.CertificateService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/certificates")
@RequiredArgsConstructor
public class CertificateController {
    private final CertificateService certificateService;

    @GetMapping("/verify/{code}")
    CertificateVerificationResponse verify(@PathVariable String code) {
        return certificateService.verify(code);
    }
}