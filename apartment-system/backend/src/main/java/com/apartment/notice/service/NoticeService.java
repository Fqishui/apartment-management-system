package com.apartment.notice.service;

import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.log.OperationLogMapper;
import com.apartment.notice.dto.NoticeSaveRequest;
import com.apartment.notice.entity.Notice;
import com.apartment.notice.mapper.NoticeMapper;
import com.apartment.notice.vo.NoticeVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 公告管理：草稿、发布、下线，业主端按有效期过滤。
 */
@Service
public class NoticeService {

    private static final String MODULE_NOTICE = "NOTICE";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final NoticeMapper noticeMapper;
    private final OperationLogMapper operationLogMapper;

    public NoticeService(NoticeMapper noticeMapper, OperationLogMapper operationLogMapper) {
        this.noticeMapper = noticeMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public PageResult<NoticeVO> adminPage(String title, String noticeStatus, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = noticeMapper.countForAdmin(title, noticeStatus);
        List<NoticeVO> list = noticeMapper.pageForAdmin(title, noticeStatus, (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    @Transactional
    public Long create(Long adminId, NoticeSaveRequest request) {
        LocalDateTime effectiveAt = parseTime(request.getEffectiveAt());
        LocalDateTime expireAt = parseTime(request.getExpireAt());
        if (effectiveAt == null) {
            effectiveAt = LocalDateTime.now();
        }
        if (expireAt != null && !expireAt.isAfter(effectiveAt)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "失效时间必须晚于生效时间");
        }

        Notice notice = new Notice();
        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setPublisherId(adminId);
        notice.setEffectiveAt(effectiveAt);
        notice.setExpireAt(expireAt);
        boolean publish = Boolean.TRUE.equals(request.getPublish());
        notice.setNoticeStatus(publish ? "PUBLISHED" : "DRAFT");
        notice.setPublishAt(publish ? LocalDateTime.now() : null);
        noticeMapper.insert(notice);
        operationLogMapper.insert(adminId, MODULE_NOTICE,
                publish ? "PUBLISH_NOTICE" : "CREATE_NOTICE", notice.getId(), "SUCCESS");
        return notice.getId();
    }

    @Transactional
    public void update(Long adminId, Long id, NoticeSaveRequest request) {
        Notice notice = noticeMapper.findById(id);
        if (notice == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        LocalDateTime effectiveAt = parseTime(request.getEffectiveAt());
        LocalDateTime expireAt = parseTime(request.getExpireAt());
        if (effectiveAt == null) {
            effectiveAt = notice.getEffectiveAt();
        }
        if (expireAt != null && !expireAt.isAfter(effectiveAt)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "失效时间必须晚于生效时间");
        }
        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setEffectiveAt(effectiveAt);
        notice.setExpireAt(expireAt);
        noticeMapper.update(notice);
        operationLogMapper.insert(adminId, MODULE_NOTICE, "UPDATE_NOTICE", id, "SUCCESS");
    }

    @Transactional
    public void publish(Long adminId, Long id) {
        if (noticeMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        if (noticeMapper.publish(id) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "该公告已处于发布状态");
        }
        operationLogMapper.insert(adminId, MODULE_NOTICE, "PUBLISH_NOTICE", id, "SUCCESS");
    }

    @Transactional
    public void offline(Long adminId, Long id) {
        if (noticeMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        if (noticeMapper.offline(id) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "该公告当前不是发布状态");
        }
        operationLogMapper.insert(adminId, MODULE_NOTICE, "OFFLINE_NOTICE", id, "SUCCESS");
    }

    @Transactional
    public void delete(Long adminId, Long id) {
        if (noticeMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        try {
            noticeMapper.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            // 已有阅读记录时，外键会拒绝物理删除
            throw new BusinessException(ResultCode.CONFLICT, "该公告已有阅读记录，不能删除，请改为下线");
        }
        operationLogMapper.insert(adminId, MODULE_NOTICE, "DELETE_NOTICE", id, "SUCCESS");
    }

    public PageResult<NoticeVO> ownerPage(Long ownerId, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = noticeMapper.countForOwner();
        List<NoticeVO> list = noticeMapper.pageForOwner(ownerId, (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    /**
     * 查看公告详情：已下线或过期的不再展示，查看时记录阅读时间。
     */
    @Transactional
    public NoticeVO ownerDetail(Long ownerId, Long noticeId) {
        NoticeVO vo = noticeMapper.findVOById(noticeId, ownerId);
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        if (!"PUBLISHED".equals(vo.getNoticeStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "公告已下线");
        }
        noticeMapper.markRead(noticeId, ownerId);
        vo.setReadFlag(1);
        return vo;
    }

    private LocalDateTime parseTime(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String value = text.trim().replace("T", " ");
        try {
            if (value.length() == 10) {
                return LocalDate.parse(value).atStartOfDay();
            }
            if (value.length() == 16) {
                return LocalDateTime.parse(value, MINUTE);
            }
            return LocalDateTime.parse(value, DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "时间格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
