package com.apartment.recommendation.service;

import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import com.apartment.recommendation.algorithm.RecommendationWeight;
import com.apartment.recommendation.algorithm.RoomFeatureExtractor;
import com.apartment.recommendation.algorithm.RoomFeatureTag;
import com.apartment.recommendation.algorithm.WeightedRecommendationAlgorithm;
import com.apartment.recommendation.dto.RoomCandidate;
import com.apartment.recommendation.dto.RoomRecommendRequest;
import com.apartment.recommendation.mapper.RecommendationMapper;
import com.apartment.recommendation.vo.RecommendationResultVO;
import com.apartment.recommendation.vo.RoomRecommendationVO;
import com.apartment.room.entity.Building;
import com.apartment.room.mapper.BuildingMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能推荐业务层：负责条件校验、候选集获取、算法调用与结果排序。
 * 推荐条件只在本次请求内生效，不写库、不影响房源状态。
 */
@Service
public class RoomRecommendationService {

    private final RecommendationMapper recommendationMapper;
    private final BuildingMapper buildingMapper;
    private final RoomFeatureExtractor featureExtractor;
    private final WeightedRecommendationAlgorithm algorithm;

    public RoomRecommendationService(RecommendationMapper recommendationMapper,
                                     BuildingMapper buildingMapper,
                                     RoomFeatureExtractor featureExtractor,
                                     WeightedRecommendationAlgorithm algorithm) {
        this.recommendationMapper = recommendationMapper;
        this.buildingMapper = buildingMapper;
        this.featureExtractor = featureExtractor;
        this.algorithm = algorithm;
    }

    public RecommendationResultVO recommend(RoomRecommendRequest request) {
        RoomRecommendRequest condition = normalize(request);

        List<RoomCandidate> candidates = recommendationMapper.findCandidates();
        List<RoomRecommendationVO> scored = new ArrayList<>();
        for (RoomCandidate candidate : candidates) {
            scored.add(algorithm.evaluate(candidate, condition));
        }
        // 得分降序；同分时按楼宇编号、房间号升序，保证结果稳定可复现
        scored.sort(Comparator.comparingDouble(RoomRecommendationVO::getScore).reversed()
                .thenComparing(RoomRecommendationVO::getBuildingCode, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(RoomRecommendationVO::getRoomNumber, Comparator.nullsLast(Comparator.naturalOrder())));

        int topN = condition.getTopN();
        List<RoomRecommendationVO> recommendations = scored.size() > topN
                ? new ArrayList<>(scored.subList(0, topN))
                : scored;

        RecommendationResultVO result = new RecommendationResultVO();
        result.setTotal(recommendations.size());
        result.setCandidateCount(candidates.size());
        result.setRecommendations(recommendations);
        return result;
    }

    /**
     * 推荐页下拉选项：户型取房源表已有值，特征取后端词典，楼宇只给启用中的。
     * 前端只提交编码，展示文案统一由后端提供，避免两端词典不一致。
     */
    public Map<String, Object> loadOptions() {
        List<String> layouts = new ArrayList<>();
        for (String layoutDesc : recommendationMapper.listLayoutDesc()) {
            String layout = featureExtractor.extractLayout(layoutDesc);
            if (!layout.isEmpty() && !layouts.contains(layout)) {
                layouts.add(layout);
            }
        }

        List<Map<String, Object>> features = new ArrayList<>();
        for (RoomFeatureTag tag : RoomFeatureTag.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", tag.getCode());
            item.put("label", tag.getLabel());
            features.add(item);
        }

        List<Map<String, Object>> buildings = new ArrayList<>();
        for (Building building : buildingMapper.findAll()) {
            if (!"ENABLED".equals(building.getBuildingStatus())) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", building.getId());
            item.put("code", building.getBuildingCode());
            item.put("name", building.getBuildingName());
            buildings.add(item);
        }

        Map<String, Object> options = new LinkedHashMap<>();
        options.put("layouts", layouts);
        options.put("features", features);
        options.put("buildings", buildings);
        return options;
    }

    /** 校验并规整推荐条件，同时把 topN 收敛到 1~20 */
    private RoomRecommendRequest normalize(RoomRecommendRequest request) {
        RoomRecommendRequest source = request == null ? new RoomRecommendRequest() : request;
        RoomRecommendRequest condition = new RoomRecommendRequest();

        String layout = source.getLayout() == null ? null : source.getLayout().trim();
        if (layout != null && layout.isEmpty()) {
            layout = null;
        }
        condition.setLayout(layout);
        condition.setMinArea(source.getMinArea());
        condition.setMaxArea(source.getMaxArea());
        condition.setBuildingId(source.getBuildingId());

        List<String> keywords = new ArrayList<>();
        if (source.getKeywords() != null) {
            for (String code : source.getKeywords()) {
                if (code == null || code.isBlank()) {
                    continue;
                }
                RoomFeatureTag tag = RoomFeatureTag.fromCode(code);
                if (tag == null) {
                    throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的推荐特征：" + code.trim());
                }
                if (!keywords.contains(tag.getCode())) {
                    keywords.add(tag.getCode());
                }
            }
        }
        condition.setKeywords(keywords);

        if (layout == null && condition.getMinArea() == null && condition.getMaxArea() == null
                && condition.getBuildingId() == null && keywords.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请至少设置一项推荐条件");
        }

        if (condition.getMinArea() != null && (condition.getMinArea() < 0 || condition.getMinArea() > 500)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "最小面积需在 0~500 平方米之间");
        }
        if (condition.getMaxArea() != null && (condition.getMaxArea() < 0 || condition.getMaxArea() > 500)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "最大面积需在 0~500 平方米之间");
        }
        if (condition.getMinArea() != null && condition.getMaxArea() != null
                && condition.getMinArea() > condition.getMaxArea()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "最小面积不能大于最大面积");
        }

        if (condition.getBuildingId() != null) {
            Building building = buildingMapper.findById(condition.getBuildingId());
            if (building == null || !"ENABLED".equals(building.getBuildingStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "所选楼宇不存在或已停用");
            }
        }

        Integer topN = source.getTopN();
        if (topN == null) {
            topN = RecommendationWeight.DEFAULT_TOP_N;
        }
        if (topN < 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "返回条数需在 1~20 之间");
        }
        condition.setTopN(Math.min(topN, RecommendationWeight.MAX_TOP_N));
        return condition;
    }
}
