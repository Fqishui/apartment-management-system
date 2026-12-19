package com.apartment.room.controller;

import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.room.entity.Building;
import com.apartment.room.service.RoomService;
import com.apartment.room.vo.RoomVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 业主端：查看可申请房源。停用房间与停用楼宇不出现在列表中。
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerRoomController {

    private final RoomService roomService;

    public OwnerRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/buildings")
    public Result<List<Building>> listBuildings() {
        List<Building> list = roomService.listBuildings().stream()
                .filter(b -> "ENABLED".equals(b.getBuildingStatus()))
                .collect(Collectors.toList());
        return Result.ok(list);
    }

    @GetMapping("/rooms")
    public Result<PageResult<RoomVO>> pageRooms(@RequestParam(required = false) Long buildingId,
                                                @RequestParam(required = false) String useStatus,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "1") int pageNum,
                                                @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(roomService.pageForOwner(buildingId, useStatus, keyword, pageNum, pageSize));
    }
}
