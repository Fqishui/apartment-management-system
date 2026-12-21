package com.apartment.room.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.room.dto.BuildingSaveRequest;
import com.apartment.room.dto.RoomSaveRequest;
import com.apartment.room.entity.Building;
import com.apartment.room.service.RoomService;
import com.apartment.room.vo.RoomVO;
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
 * 运营端：楼宇与房间维护。
 */
@RestController
@RequestMapping("/api/operator")
public class OperatorRoomController {

    private final RoomService roomService;

    public OperatorRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/buildings")
    public Result<List<Building>> listBuildings() {
        return Result.ok(roomService.listBuildings());
    }

    @PostMapping("/buildings")
    public Result<Long> createBuilding(@Valid @RequestBody BuildingSaveRequest request) {
        return Result.ok(roomService.createBuilding(AuthContext.require().getId(), request));
    }

    @PutMapping("/buildings/{id}")
    public Result<Void> updateBuilding(@PathVariable Long id, @Valid @RequestBody BuildingSaveRequest request) {
        roomService.updateBuilding(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @DeleteMapping("/buildings/{id}")
    public Result<Void> deleteBuilding(@PathVariable Long id) {
        roomService.deleteBuilding(AuthContext.require().getId(), id);
        return Result.ok();
    }

    @GetMapping("/rooms")
    public Result<PageResult<RoomVO>> pageRooms(@RequestParam(required = false) Long buildingId,
                                                @RequestParam(required = false) String useStatus,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "1") int pageNum,
                                                @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(roomService.pageForAdmin(buildingId, useStatus, keyword, pageNum, pageSize));
    }

    @PostMapping("/rooms")
    public Result<Long> createRoom(@Valid @RequestBody RoomSaveRequest request) {
        return Result.ok(roomService.createRoom(AuthContext.require().getId(), request));
    }

    @PutMapping("/rooms/{id}")
    public Result<Void> updateRoom(@PathVariable Long id, @Valid @RequestBody RoomSaveRequest request) {
        roomService.updateRoom(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @PutMapping("/rooms/{id}/status")
    public Result<Void> changeRoomStatus(@PathVariable Long id, @RequestParam boolean disabled) {
        roomService.changeRoomStatus(AuthContext.require().getId(), id, disabled);
        return Result.ok();
    }

    @DeleteMapping("/rooms/{id}")
    public Result<Void> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(AuthContext.require().getId(), id);
        return Result.ok();
    }
}
