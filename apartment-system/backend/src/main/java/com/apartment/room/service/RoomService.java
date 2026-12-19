package com.apartment.room.service;

import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.log.OperationLogMapper;
import com.apartment.room.dto.BuildingSaveRequest;
import com.apartment.room.dto.RoomSaveRequest;
import com.apartment.room.entity.Building;
import com.apartment.room.entity.Room;
import com.apartment.room.mapper.BuildingMapper;
import com.apartment.room.mapper.RoomMapper;
import com.apartment.room.vo.RoomVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 楼宇与房间管理。
 * 房间的占用与释放只能由入住、退房业务更新，本服务的编辑接口不修改使用状态。
 */
@Service
public class RoomService {

    private static final String MODULE_ROOM = "ROOM";

    private final BuildingMapper buildingMapper;
    private final RoomMapper roomMapper;
    private final OperationLogMapper operationLogMapper;

    public RoomService(BuildingMapper buildingMapper, RoomMapper roomMapper,
                       OperationLogMapper operationLogMapper) {
        this.buildingMapper = buildingMapper;
        this.roomMapper = roomMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public List<Building> listBuildings() {
        return buildingMapper.findAll();
    }

    @Transactional
    public Long createBuilding(Long adminId, BuildingSaveRequest request) {
        if (buildingMapper.countByCode(request.getBuildingCode()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "楼宇编码已存在");
        }
        Building building = new Building();
        building.setBuildingCode(request.getBuildingCode());
        building.setBuildingName(request.getBuildingName());
        building.setAddressDesc(request.getAddressDesc());
        building.setBuildingStatus(request.getBuildingStatus() == null
                ? "ENABLED" : request.getBuildingStatus());
        buildingMapper.insert(building);
        operationLogMapper.insert(adminId, MODULE_ROOM, "CREATE_BUILDING", building.getId(), "SUCCESS");
        return building.getId();
    }

    @Transactional
    public void updateBuilding(Long adminId, Long id, BuildingSaveRequest request) {
        Building building = buildingMapper.findById(id);
        if (building == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "楼宇不存在");
        }
        building.setBuildingName(request.getBuildingName());
        building.setAddressDesc(request.getAddressDesc());
        if (request.getBuildingStatus() != null) {
            building.setBuildingStatus(request.getBuildingStatus());
        }
        buildingMapper.update(building);
        operationLogMapper.insert(adminId, MODULE_ROOM, "UPDATE_BUILDING", id, "SUCCESS");
    }

    @Transactional
    public void deleteBuilding(Long adminId, Long id) {
        if (buildingMapper.countRooms(id) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该楼宇下还有房间，不能删除");
        }
        buildingMapper.deleteById(id);
        operationLogMapper.insert(adminId, MODULE_ROOM, "DELETE_BUILDING", id, "SUCCESS");
    }

    @Transactional
    public Long createRoom(Long adminId, RoomSaveRequest request) {
        if (buildingMapper.findById(request.getBuildingId()) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "楼宇不存在");
        }
        if (roomMapper.countByNumber(request.getBuildingId(), request.getRoomNumber()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该楼宇下房间号已存在");
        }
        Room room = new Room();
        room.setBuildingId(request.getBuildingId());
        room.setRoomNumber(request.getRoomNumber());
        room.setLayoutDesc(request.getLayoutDesc());
        room.setPublicDesc(request.getPublicDesc());
        room.setUseStatus(BizConst.RoomStatus.VACANT);
        roomMapper.insert(room);
        operationLogMapper.insert(adminId, MODULE_ROOM, "CREATE_ROOM", room.getId(), "SUCCESS");
        return room.getId();
    }

    @Transactional
    public void updateRoom(Long adminId, Long id, RoomSaveRequest request) {
        Room room = roomMapper.findById(id);
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        room.setRoomNumber(request.getRoomNumber());
        room.setLayoutDesc(request.getLayoutDesc());
        room.setPublicDesc(request.getPublicDesc());
        roomMapper.update(room);
        operationLogMapper.insert(adminId, MODULE_ROOM, "UPDATE_ROOM", id, "SUCCESS");
    }

    /**
     * 停用 / 启用房间。已入住的房间必须先办结退房，不能直接改状态。
     */
    @Transactional
    public void changeRoomStatus(Long adminId, Long id, boolean disable) {
        Room room = roomMapper.findById(id);
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        if (BizConst.RoomStatus.OCCUPIED.equals(room.getUseStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "房间已有有效入住，请先办理退房");
        }
        String target = disable ? BizConst.RoomStatus.DISABLED : BizConst.RoomStatus.VACANT;
        if (roomMapper.changeStatusFromVacant(id, target) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "房间状态已变化，请刷新后重试");
        }
        operationLogMapper.insert(adminId, MODULE_ROOM,
                disable ? "DISABLE_ROOM" : "ENABLE_ROOM", id, "SUCCESS");
    }

    @Transactional
    public void deleteRoom(Long adminId, Long id) {
        Room room = roomMapper.findById(id);
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        if (!BizConst.RoomStatus.VACANT.equals(room.getUseStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "只有空置房间可以删除");
        }
        try {
            roomMapper.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            // 房间存在历史申请或入住记录时，数据库外键会拒绝删除
            throw new BusinessException(ResultCode.CONFLICT, "该房间已有历史业务记录，不能删除，请改为停用");
        }
        operationLogMapper.insert(adminId, MODULE_ROOM, "DELETE_ROOM", id, "SUCCESS");
    }

    public PageResult<RoomVO> pageForAdmin(Long buildingId, String useStatus, String keyword,
                                           int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = roomMapper.countForAdmin(buildingId, useStatus, keyword);
        List<RoomVO> list = roomMapper.pageForAdmin(buildingId, useStatus, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    public PageResult<RoomVO> pageForOwner(Long buildingId, String useStatus, String keyword,
                                           int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = roomMapper.countForOwner(buildingId, useStatus, keyword);
        List<RoomVO> list = roomMapper.pageForOwner(buildingId, useStatus, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }
}
