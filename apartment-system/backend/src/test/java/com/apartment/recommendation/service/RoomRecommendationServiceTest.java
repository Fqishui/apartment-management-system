package com.apartment.recommendation.service;

import com.apartment.common.BusinessException;
import com.apartment.recommendation.algorithm.RoomFeatureExtractor;
import com.apartment.recommendation.algorithm.WeightedRecommendationAlgorithm;
import com.apartment.recommendation.dto.RoomCandidate;
import com.apartment.recommendation.dto.RoomRecommendRequest;
import com.apartment.recommendation.mapper.RecommendationMapper;
import com.apartment.recommendation.vo.RecommendationResultVO;
import com.apartment.room.entity.Building;
import com.apartment.room.mapper.BuildingMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 推荐业务层校验与排序测试：对应接口联调前的边界用例。
 */
@ExtendWith(MockitoExtension.class)
class RoomRecommendationServiceTest {

    @Mock
    private RecommendationMapper recommendationMapper;

    @Mock
    private BuildingMapper buildingMapper;

    private RoomRecommendationService service;

    @BeforeEach
    void setUp() {
        RoomFeatureExtractor extractor = new RoomFeatureExtractor();
        service = new RoomRecommendationService(recommendationMapper, buildingMapper,
                extractor, new WeightedRecommendationAlgorithm(extractor));
    }

    private RoomCandidate candidate(long roomId, long buildingId, String code, String number,
                                    String layoutDesc, String publicDesc) {
        RoomCandidate candidate = new RoomCandidate();
        candidate.setRoomId(roomId);
        candidate.setBuildingId(buildingId);
        candidate.setBuildingCode(code);
        candidate.setBuildingName(code + " 栋");
        candidate.setRoomNumber(number);
        candidate.setLayoutDesc(layoutDesc);
        candidate.setPublicDesc(publicDesc);
        candidate.setAddressDesc("园区内");
        return candidate;
    }

    private Building enabledBuilding(long id) {
        Building building = new Building();
        building.setId(id);
        building.setBuildingCode("D");
        building.setBuildingName("D 栋");
        building.setBuildingStatus("ENABLED");
        return building;
    }

    @Test
    @DisplayName("未设置任何偏好时返回 400 提示")
    void rejectEmptyCondition() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        BusinessException e = assertThrows(BusinessException.class, () -> service.recommend(request));
        assertEquals("请至少设置一项推荐条件", e.getMessage());
    }

    @Test
    @DisplayName("关键词不在后端词典中时返回 400 提示")
    void rejectUnknownKeyword() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setKeywords(List.of("NOT_EXIST"));
        BusinessException e = assertThrows(BusinessException.class, () -> service.recommend(request));
        assertEquals("不支持的推荐特征：NOT_EXIST", e.getMessage());
    }

    @Test
    @DisplayName("楼宇不存在或已停用时返回 400 提示")
    void rejectDisabledBuilding() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setBuildingId(99L);
        when(buildingMapper.findById(99L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.recommend(request));
        assertEquals("所选楼宇不存在或已停用", e.getMessage());
    }

    @Test
    @DisplayName("topN 小于 1 时返回 400 提示")
    void rejectInvalidTopN() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setLayout("两室一厅");
        request.setTopN(0);

        BusinessException e = assertThrows(BusinessException.class, () -> service.recommend(request));
        assertEquals("返回条数需在 1~20 之间", e.getMessage());
    }

    @Test
    @DisplayName("结果按得分降序排列，topN 生效")
    void sortByScoreAndLimit() {
        RoomCandidate d201 = candidate(15L, 4L, "D", "D201", "两室一厅 / 56㎡", "南北通透，带阳台");
        RoomCandidate b301 = candidate(6L, 2L, "B", "B301", "两室一厅 / 60㎡", "高层视野好");
        when(recommendationMapper.findCandidates()).thenReturn(Arrays.asList(b301, d201));
        when(buildingMapper.findById(4L)).thenReturn(enabledBuilding(4L));

        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setLayout("两室一厅");
        request.setBuildingId(4L);
        request.setTopN(1);

        RecommendationResultVO result = service.recommend(request);

        // D201 户型 + 楼宇全中 100 分，B301 仅户型命中 70 分
        assertEquals(2, result.getCandidateCount());
        assertEquals(1, result.getTotal());
        assertEquals(15L, result.getRecommendations().get(0).getRoomId());
        assertEquals(100.0, result.getRecommendations().get(0).getScore());
    }
}
