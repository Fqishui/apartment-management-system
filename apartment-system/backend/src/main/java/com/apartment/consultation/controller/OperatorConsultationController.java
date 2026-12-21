package com.apartment.consultation.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.consultation.dto.CategorySaveRequest;
import com.apartment.consultation.dto.KnowledgeSaveRequest;
import com.apartment.consultation.entity.ConsultationKnowledge;
import com.apartment.consultation.entity.DialogueRecord;
import com.apartment.consultation.entity.KnowledgeCategory;
import com.apartment.consultation.service.ConsultationService;
import com.apartment.consultation.service.KnowledgeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 运营端：知识库维护与未命中问题处理。
 */
@RestController
@RequestMapping("/api/operator")
public class OperatorConsultationController {

    private final KnowledgeService knowledgeService;
    private final ConsultationService consultationService;

    public OperatorConsultationController(KnowledgeService knowledgeService,
                                          ConsultationService consultationService) {
        this.knowledgeService = knowledgeService;
        this.consultationService = consultationService;
    }

    @GetMapping("/knowledge-categories")
    public Result<List<KnowledgeCategory>> categories() {
        return Result.ok(knowledgeService.listCategories());
    }

    @PostMapping("/knowledge-categories")
    public Result<Long> createCategory(@Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(knowledgeService.createCategory(AuthContext.require().getId(), request));
    }

    @PutMapping("/knowledge-categories/{id}")
    public Result<Void> updateCategory(@PathVariable Long id, @Valid @RequestBody CategorySaveRequest request) {
        knowledgeService.updateCategory(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @GetMapping("/knowledge")
    public Result<PageResult<ConsultationKnowledge>> page(@RequestParam(required = false) Long categoryId,
                                                          @RequestParam(required = false) String validStatus,
                                                          @RequestParam(required = false) String keyword,
                                                          @RequestParam(defaultValue = "1") int pageNum,
                                                          @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(knowledgeService.page(categoryId, validStatus, keyword, pageNum, pageSize));
    }

    @PostMapping("/knowledge")
    public Result<Long> create(@Valid @RequestBody KnowledgeSaveRequest request) {
        return Result.ok(knowledgeService.create(AuthContext.require().getId(), request));
    }

    @PutMapping("/knowledge/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody KnowledgeSaveRequest request) {
        knowledgeService.update(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @PutMapping("/knowledge/{id}/status")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestParam boolean enabled) {
        knowledgeService.toggleStatus(AuthContext.require().getId(), id, enabled);
        return Result.ok();
    }

    @DeleteMapping("/knowledge/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        knowledgeService.delete(AuthContext.require().getId(), id);
        return Result.ok();
    }

    @GetMapping("/dialogues/unmatched")
    public Result<PageResult<DialogueRecord>> unmatched(@RequestParam(required = false) String keyword,
                                                        @RequestParam(defaultValue = "1") int pageNum,
                                                        @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(consultationService.unmatchedPage(keyword, pageNum, pageSize));
    }
}
