package com.apartment.consultation.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.Result;
import com.apartment.consultation.dto.AskRequest;
import com.apartment.consultation.entity.DialogueRecord;
import com.apartment.consultation.entity.DialogueSession;
import com.apartment.consultation.service.ConsultationService;
import com.apartment.consultation.vo.AskResultVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 业主端：智能咨询。
 */
@RestController
@RequestMapping("/api/owner/consultation")
public class OwnerConsultationController {

    private final ConsultationService consultationService;

    public OwnerConsultationController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    @PostMapping("/ask")
    public Result<AskResultVO> ask(@Valid @RequestBody AskRequest request) {
        return Result.ok(consultationService.ask(AuthContext.require().getId(), request));
    }

    @GetMapping("/sessions")
    public Result<List<DialogueSession>> sessions() {
        return Result.ok(consultationService.listSessions(AuthContext.require().getId()));
    }

    @GetMapping("/sessions/{id}/records")
    public Result<List<DialogueRecord>> records(@PathVariable Long id) {
        return Result.ok(consultationService.listRecords(AuthContext.require().getId(), id));
    }

    @PutMapping("/sessions/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        consultationService.closeSession(AuthContext.require().getId(), id);
        return Result.ok();
    }
}
