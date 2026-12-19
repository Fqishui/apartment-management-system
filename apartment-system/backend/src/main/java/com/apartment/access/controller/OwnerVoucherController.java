package com.apartment.access.controller;

import com.apartment.access.service.VoucherService;
import com.apartment.auth.AuthContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 业主端：下载本人的入住凭证。
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerVoucherController {

    private final VoucherService voucherService;

    public OwnerVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping("/stays/{stayId}/voucher")
    public ResponseEntity<byte[]> download(@PathVariable Long stayId) {
        VoucherService.VoucherFile file = voucherService.download(AuthContext.require().getId(), stayId);
        String encoded = URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"voucher.html\"; filename*=UTF-8''" + encoded)
                .body(file.getContent());
    }
}
