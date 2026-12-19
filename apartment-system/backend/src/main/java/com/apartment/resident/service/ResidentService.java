package com.apartment.resident.service;

import com.apartment.application.entity.StayRecord;
import com.apartment.application.mapper.StayMapper;
import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.log.OperationLogMapper;
import com.apartment.resident.dto.VehicleApplyRequest;
import com.apartment.resident.dto.VisitorApplyRequest;
import com.apartment.resident.entity.VehicleRegistration;
import com.apartment.resident.entity.VisitorReservation;
import com.apartment.resident.mapper.VehicleMapper;
import com.apartment.resident.mapper.VisitorMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 访客预约与车辆登记。
 * 两件事都以"当前有效的入住记录"为前提，业主只能操作自己的记录。
 */
@Service
public class ResidentService {

    private static final String MODULE_RESIDENT = "RESIDENT";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final VisitorMapper visitorMapper;
    private final VehicleMapper vehicleMapper;
    private final StayMapper stayMapper;
    private final OperationLogMapper operationLogMapper;

    public ResidentService(VisitorMapper visitorMapper, VehicleMapper vehicleMapper,
                           StayMapper stayMapper, OperationLogMapper operationLogMapper) {
        this.visitorMapper = visitorMapper;
        this.vehicleMapper = vehicleMapper;
        this.stayMapper = stayMapper;
        this.operationLogMapper = operationLogMapper;
    }

    // ---------------- 访客预约 ----------------

    @Transactional
    public Long submitVisitor(Long ownerId, VisitorApplyRequest request) {
        StayRecord stay = requireActiveStay(ownerId, request.getStayId());

        VisitorReservation reservation = new VisitorReservation();
        reservation.setOwnerId(ownerId);
        reservation.setStayId(stay.getId());
        reservation.setVisitorName(request.getVisitorName());
        reservation.setVisitorPhone(request.getVisitorPhone());
        reservation.setExpectedArriveAt(parseRequiredTime(request.getExpectedArriveAt(), "预计到访时间"));
        reservation.setVisitReason(request.getVisitReason());
        visitorMapper.insert(reservation);
        return reservation.getId();
    }

    public List<VisitorReservation> ownerVisitors(Long ownerId) {
        return visitorMapper.listByOwner(ownerId);
    }

    @Transactional
    public void cancelVisitor(Long ownerId, Long id) {
        if (visitorMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "访客预约不存在");
        }
        if (visitorMapper.cancelByOwner(id, ownerId) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "只能取消本人待处理的预约");
        }
    }

    public PageResult<VisitorReservation> adminVisitorPage(String recordStatus, String keyword,
                                                            int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = visitorMapper.countForAdmin(recordStatus, keyword);
        List<VisitorReservation> list = visitorMapper.pageForAdmin(recordStatus, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    @Transactional
    public void reviewVisitor(Long adminId, Long id, boolean confirm) {
        if (visitorMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "访客预约不存在");
        }
        String target = confirm ? "CONFIRMED" : "CANCELLED";
        if (visitorMapper.changeStatusFromSubmitted(id, target) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "该记录已处理，不能重复操作");
        }
        operationLogMapper.insert(adminId, MODULE_RESIDENT,
                confirm ? "CONFIRM_VISITOR" : "CANCEL_VISITOR", id, "SUCCESS");
    }

    // ---------------- 车辆登记 ----------------

    @Transactional
    public Long submitVehicle(Long ownerId, VehicleApplyRequest request) {
        StayRecord stay = requireActiveStay(ownerId, request.getStayId());
        if (vehicleMapper.countActiveByPlate(request.getPlateNumber()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该车牌已有有效的登记记录");
        }

        VehicleRegistration registration = new VehicleRegistration();
        registration.setOwnerId(ownerId);
        registration.setStayId(stay.getId());
        registration.setPlateNumber(request.getPlateNumber().toUpperCase());
        registration.setVehicleType(request.getVehicleType());
        registration.setEntryAt(LocalDateTime.now());
        vehicleMapper.insert(registration);
        return registration.getId();
    }

    public List<VehicleRegistration> ownerVehicles(Long ownerId) {
        return vehicleMapper.listByOwner(ownerId);
    }

    @Transactional
    public void cancelVehicle(Long ownerId, Long id) {
        if (vehicleMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "车辆登记不存在");
        }
        if (vehicleMapper.cancelByOwner(id, ownerId) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "只能取消本人待处理的登记");
        }
    }

    public PageResult<VehicleRegistration> adminVehiclePage(String recordStatus, String keyword,
                                                            int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = vehicleMapper.countForAdmin(recordStatus, keyword);
        List<VehicleRegistration> list = vehicleMapper.pageForAdmin(recordStatus, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    @Transactional
    public void reviewVehicle(Long adminId, Long id, boolean confirm) {
        if (vehicleMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "车辆登记不存在");
        }
        String target = confirm ? "CONFIRMED" : "CANCELLED";
        if (vehicleMapper.changeStatusFromSubmitted(id, target) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "该记录已处理，不能重复操作");
        }
        operationLogMapper.insert(adminId, MODULE_RESIDENT,
                confirm ? "CONFIRM_VEHICLE" : "CANCEL_VEHICLE", id, "SUCCESS");
    }

    // ---------------- 公共校验 ----------------

    private StayRecord requireActiveStay(Long ownerId, Long stayId) {
        StayRecord stay = stayMapper.findById(stayId);
        if (stay == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }
        if (!stay.getOwnerId().equals(ownerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能使用本人的入住记录办理");
        }
        if (!BizConst.StayStatus.ACTIVE.equals(stay.getStayStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "需要有效的入住记录才能办理");
        }
        return stay;
    }

    private LocalDateTime parseRequiredTime(String text, String fieldName) {
        if (text == null || text.trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请填写" + fieldName);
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
            throw new BusinessException(ResultCode.BAD_REQUEST, fieldName + "格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
