package com.apartment.notice.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.notice.service.NoticeService;
import com.apartment.notice.vo.NoticeVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 业主端：查看已发布且在有效期内的公告。
 */
@RestController
@RequestMapping("/api/owner/notices")
public class OwnerNoticeController {

    private final NoticeService noticeService;

    public OwnerNoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public Result<PageResult<NoticeVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(noticeService.ownerPage(AuthContext.require().getId(), pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<NoticeVO> detail(@PathVariable Long id) {
        return Result.ok(noticeService.ownerDetail(AuthContext.require().getId(), id));
    }
}
