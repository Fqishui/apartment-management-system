package com.apartment.recommendation.algorithm;

import com.apartment.recommendation.dto.RoomCandidate;
import com.apartment.recommendation.dto.RoomRecommendRequest;
import com.apartment.recommendation.vo.RoomRecommendationVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 多维加权推荐算法单元测试，覆盖论文第 5 章中的 T01~T09。
 * 期望值全部按公式 S = Σ(wᵢSᵢ)/Σwᵢ 手算，不使用算法内部方法算期望值。
 */
class WeightedRecommendationAlgorithmTest {

    private final RoomFeatureExtractor extractor = new RoomFeatureExtractor();
    private final WeightedRecommendationAlgorithm algorithm = new WeightedRecommendationAlgorithm(extractor);

    /** D 栋 201：两室一厅 / 56㎡，南北通透，带阳台 */
    private RoomCandidate d201() {
        RoomCandidate candidate = new RoomCandidate();
        candidate.setRoomId(15L);
        candidate.setBuildingId(4L);
        candidate.setBuildingCode("D");
        candidate.setBuildingName("D 栋");
        candidate.setRoomNumber("D201");
        candidate.setLayoutDesc("两室一厅 / 56㎡");
        candidate.setPublicDesc("南北通透，带阳台");
        candidate.setAddressDesc("园区西侧，近 4 号门");
        return candidate;
    }

    /** B 栋 101：一室一厅 / 40㎡，近园区超市 */
    private RoomCandidate b101() {
        RoomCandidate candidate = new RoomCandidate();
        candidate.setRoomId(4L);
        candidate.setBuildingId(2L);
        candidate.setBuildingCode("B");
        candidate.setBuildingName("B 栋");
        candidate.setRoomNumber("B101");
        candidate.setLayoutDesc("一室一厅 / 40㎡");
        candidate.setPublicDesc("近园区超市");
        candidate.setAddressDesc("园区中部，1-6 层");
        return candidate;
    }

    private RoomRecommendRequest layoutRequest(String layout) {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setLayout(layout);
        return request;
    }

    private RoomRecommendRequest areaRequest(Integer min, Integer max) {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setMinArea(min);
        request.setMaxArea(max);
        return request;
    }

    @Test
    @DisplayName("T01 户型一致：户型维度 100 分，未设置维度保持 null")
    void t01LayoutMatched() {
        RoomRecommendationVO vo = algorithm.evaluate(d201(), layoutRequest("两室一厅"));

        assertEquals(100.0, vo.getScoreDetails().getLayoutScore());
        assertEquals(100.0, vo.getScore());
        // 未设置面积/楼宇/描述偏好，明细必须为 null，前端显示“未设置”
        assertNull(vo.getScoreDetails().getAreaScore());
        assertNull(vo.getScoreDetails().getBuildingScore());
        assertNull(vo.getScoreDetails().getDescriptionScore());
    }

    @Test
    @DisplayName("T02 户型不一致：户型维度 0 分")
    void t02LayoutNotMatched() {
        RoomRecommendationVO vo = algorithm.evaluate(d201(), layoutRequest("三室一厅"));

        assertEquals(0.0, vo.getScoreDetails().getLayoutScore());
        assertEquals(0.0, vo.getScore());
    }

    @Test
    @DisplayName("T03 面积落在期望区间：面积维度 100 分")
    void t03AreaInRange() {
        RoomRecommendationVO vo = algorithm.evaluate(d201(), areaRequest(50, 65));

        assertEquals(100.0, vo.getScoreDetails().getAreaScore());
        assertEquals(100.0, vo.getScore());
    }

    @Test
    @DisplayName("T04 面积偏差 10㎡：面积维度 50 分")
    void t04AreaDeviation() {
        // 56㎡ 对 40~46㎡，偏差 10㎡；100 - 10/10*50 = 50
        RoomRecommendationVO vo = algorithm.evaluate(d201(), areaRequest(40, 46));

        assertEquals(50.0, vo.getScoreDetails().getAreaScore());
        assertEquals(50.0, vo.getScore());
    }

    @Test
    @DisplayName("T05 楼宇匹配 100 分、不匹配 0 分")
    void t05BuildingMatched() {
        RoomRecommendRequest matched = new RoomRecommendRequest();
        matched.setBuildingId(4L);
        assertEquals(100.0, algorithm.evaluate(d201(), matched).getScoreDetails().getBuildingScore());

        RoomRecommendRequest mismatched = new RoomRecommendRequest();
        mismatched.setBuildingId(1L);
        RoomRecommendationVO vo = algorithm.evaluate(d201(), mismatched);
        assertEquals(0.0, vo.getScoreDetails().getBuildingScore());
        assertEquals(0.0, vo.getScore());
    }

    @Test
    @DisplayName("T06 两项描述特征全中：描述维度 100 分")
    void t06AllKeywordsMatched() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setKeywords(List.of("SOUTH", "BALCONY"));
        RoomRecommendationVO vo = algorithm.evaluate(d201(), request);

        // “南北通透”命中朝南，“带阳台”命中阳台
        assertEquals(100.0, vo.getScoreDetails().getDescriptionScore());
        assertEquals(100.0, vo.getScore());
    }

    @Test
    @DisplayName("T07 两项特征只中一项：描述维度 50 分")
    void t07HalfKeywordsMatched() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setKeywords(List.of("BALCONY", "MARKET"));
        RoomRecommendationVO vo = algorithm.evaluate(d201(), request);

        // D201 有阳台、附近无超市，命中 1/2
        assertEquals(50.0, vo.getScoreDetails().getDescriptionScore());
        assertEquals(50.0, vo.getScore());
    }

    @Test
    @DisplayName("T08 仅设置户型：动态权重归一化后仍为 100 分，而非 35 分")
    void t08SingleDimensionNormalized() {
        RoomRecommendationVO vo = algorithm.evaluate(d201(), layoutRequest("两室一厅"));

        // S = 0.35*100 / 0.35 = 100
        assertEquals(100.0, vo.getScore());
        assertEquals("HIGH", vo.getMatchLevel());
    }

    @Test
    @DisplayName("T09 房源缺少面积信息：面积维度记 0 分且仍计入分母")
    void t09AreaMissing() {
        RoomCandidate noArea = d201();
        noArea.setLayoutDesc("两室一厅");
        RoomRecommendationVO vo = algorithm.evaluate(noArea, areaRequest(50, 65));

        assertEquals(0.0, vo.getScoreDetails().getAreaScore());
        assertEquals(0.0, vo.getScore());
        assertTrue(vo.getReasons().stream().anyMatch(reason -> reason.contains("未标注面积")));
    }

    @Test
    @DisplayName("多维度加权：户型 + 面积 + 楼宇 + 描述按 0.35/0.30/0.15/0.20 合成")
    void multiDimensionWeighted() {
        RoomRecommendRequest request = new RoomRecommendRequest();
        request.setLayout("两室一厅");      // 100
        request.setMinArea(50);
        request.setMaxArea(65);            // 100
        request.setBuildingId(1L);         // A 栋不匹配，0
        request.setKeywords(Collections.singletonList("BALCONY")); // 100
        RoomRecommendationVO vo = algorithm.evaluate(d201(), request);

        // (0.35*100 + 0.30*100 + 0.15*0 + 0.20*100) / 1.00 = 85
        assertEquals(85.0, vo.getScore());
        assertEquals("HIGH", vo.getMatchLevel());
        assertNotNull(vo.getReasons());
        assertEquals(4, vo.getReasons().size());
    }

    @Test
    @DisplayName("面积同义词与描述提取：'三室一厅 / 89㎡' 可解析出 89")
    void areaAndLayoutExtraction() {
        assertEquals("三室一厅", extractor.extractLayout("三室一厅 / 89㎡"));
        assertEquals(89.0, extractor.extractArea("三室一厅 / 89㎡"));
        assertEquals(56.5, extractor.extractArea("两室一厅 56.5 平方米"));
        assertNull(extractor.extractArea("两室一厅"));
    }
}
