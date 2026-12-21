package com.apartment.notice.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.notice.dto.NoticeSaveRequest;
import com.apartment.notice.service.NoticeService;
import com.apartment.notice.vo.NoticeVO;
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

/**
 * 运营端：公告维护与发布。
 */
@RestController
@RequestMapping("/api/operator/notices")
public class OperatorNoticeController {

    private final NoticeService noticeService;

    public OperatorNoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public Result<PageResult<NoticeVO>> page(@RequestParam(required = false) String title,
                                             @RequestParam(required = false) String noticeStatus,
                                             @RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(noticeService.adminPage(title, noticeStatus, pageNum, pageSize));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody NoticeSaveRequest request) {
        return Result.ok(noticeService.create(AuthContext.require().getId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NoticeSaveRequest request) {
        noticeService.update(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @PostMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable Long id) {
        noticeService.publish(AuthContext.require().getId(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/offline")
    public Result<Void> offline(@PathVariable Long id) {
        noticeService.offline(AuthContext.require().getId(), id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(AuthContext.require().getId(), id);
        return Result.ok();
    }
}
