package com.apartment.access.service;

import com.apartment.access.dto.AccessAreaSaveRequest;
import com.apartment.access.dto.PermissionSaveRequest;
import com.apartment.access.entity.AccessArea;
import com.apartment.access.entity.AccessPermission;
import com.apartment.access.mapper.AccessAreaMapper;
import com.apartment.access.mapper.AccessPermissionMapper;
import com.apartment.access.vo.AccessPermissionVO;
import com.apartment.application.entity.StayRecord;
import com.apartment.application.mapper.StayMapper;
import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import com.apartment.log.OperationLogMapper;
import com.apartment.room.entity.Room;
import com.apartment.room.mapper.RoomMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 门禁权限配置。
 * 配置保存只代表系统内的授权记录成立，不涉及实体设备对接。
 */
@Service
public class AccessService {

    private static final String MODULE_ACCESS = "ACCESS";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AccessAreaMapper areaMapper;
    private final AccessPermissionMapper permissionMapper;
    private final StayMapper stayMapper;
    private final RoomMapper roomMapper;
    private final OperationLogMapper operationLogMapper;

    public AccessService(AccessAreaMapper areaMapper, AccessPermissionMapper permissionMapper,
                         StayMapper stayMapper, RoomMapper roomMapper,
                         OperationLogMapper operationLogMapper) {
        this.areaMapper = areaMapper;
        this.permissionMapper = permissionMapper;
        this.stayMapper = stayMapper;
        this.roomMapper = roomMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public List<AccessArea> listAreas() {
        return areaMapper.findAll();
    }

    @Transactional
    public Long createArea(Long adminId, AccessAreaSaveRequest request) {
        if (areaMapper.findByCode(request.getAreaCode()) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "区域编码已存在");
        }
        AccessArea area = new AccessArea();
        area.setAreaCode(request.getAreaCode());
        area.setAreaName(request.getAreaName());
        area.setBuildingId(request.getBuildingId());
        area.setAreaStatus(request.getAreaStatus() == null ? "ENABLED" : request.getAreaStatus());
        areaMapper.insert(area);
        operationLogMapper.insert(adminId, MODULE_ACCESS, "CREATE_AREA", area.getId(), "SUCCESS");
        return area.getId();
    }

    @Transactional
    public void updateArea(Long adminId, Long id, AccessAreaSaveRequest request) {
        AccessArea area = areaMapper.findById(id);
        if (area == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "区域不存在");
        }
        area.setAreaName(request.getAreaName());
        if (request.getAreaStatus() != null) {
            area.setAreaStatus(request.getAreaStatus());
        }
        areaMapper.update(area);
        operationLogMapper.insert(adminId, MODULE_ACCESS, "UPDATE_AREA", id, "SUCCESS");
    }

    public List<AccessPermissionVO> listPermissions(Long ownerId, Long stayId, String permissionStatus) {
        return permissionMapper.listVO(ownerId, stayId, permissionStatus);
    }

    /**
     * 配置授权：锁定入住记录后重新校验状态，与退房事务互斥。
     */
    @Transactional
    public Long grant(Long adminId, PermissionSaveRequest request) {
        StayRecord stay = stayMapper.lockById(request.getStayId());
        if (stay == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }
        if (!BizConst.StayStatus.ACTIVE.equals(stay.getStayStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该入住已结束，不能配置门禁权限");
        }

        AccessArea area = areaMapper.findByCode(request.getAccessScope());
        if (area == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "门禁区域不存在");
        }
        if (!"ENABLED".equals(area.getAreaStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该门禁区域已停用");
        }

        Room room = roomMapper.findById(stay.getRoomId());
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        if (!area.getBuildingId().equals(room.getBuildingId())) {
            throw new BusinessException(ResultCode.CONFLICT, "授权区域与入住房间所属楼宇不一致");
        }
        if (permissionMapper.countOpenByStayAndScope(stay.getId(), area.getAreaCode()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该入住在此区域已有有效授权");
        }

        LocalDateTime effectiveAt = parseTime(request.getEffectiveAt());
        if (effectiveAt == null) {
            effectiveAt = LocalDateTime.now();
        }
        LocalDateTime expireAt = parseTime(request.getExpireAt());
        if (expireAt != null && !expireAt.isAfter(effectiveAt)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "失效时间必须晚于生效时间");
        }

        // 确认入住时建立的 PENDING 记录直接补全，不再新增一条
        List<AccessPermissionVO> pending = permissionMapper.listVO(null, stay.getId(), "PENDING");
        if (!pending.isEmpty()) {
            Long pendingId = pending.get(0).getId();
            if (permissionMapper.activate(pendingId, area.getAreaCode(), effectiveAt, expireAt) != 1) {
                throw new BusinessException(ResultCode.CONFLICT, "授权记录状态已变化，请刷新后重试");
            }
            operationLogMapper.insert(adminId, MODULE_ACCESS, "GRANT_ACCESS", pendingId, "SUCCESS");
            return pendingId;
        }

        permissionMapper.insertWithScope(stay.getId(), stay.getOwnerId(), area.getAreaCode(), effectiveAt, expireAt);
        List<AccessPermissionVO> created = permissionMapper.listVO(stay.getOwnerId(), stay.getId(), "VALID");
        Long newId = created.isEmpty() ? null : created.get(0).getId();
        operationLogMapper.insert(adminId, MODULE_ACCESS, "GRANT_ACCESS", newId, "SUCCESS");
        return newId;
    }

    @Transactional
    public void revoke(Long adminId, Long permissionId) {
        AccessPermission permission = permissionMapper.findById(permissionId);
        if (permission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "门禁权限不存在");
        }
        if (permissionMapper.revoke(permissionId) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "该权限已失效，不能重复撤销");
        }
        operationLogMapper.insert(adminId, MODULE_ACCESS, "REVOKE_ACCESS", permissionId, "SUCCESS");
    }

    /**
     * 业主查看本人门禁授权，只能看到自己的记录。
     */
    public List<AccessPermissionVO> ownerPermissions(Long ownerId) {
        return permissionMapper.listVO(ownerId, null, null);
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
