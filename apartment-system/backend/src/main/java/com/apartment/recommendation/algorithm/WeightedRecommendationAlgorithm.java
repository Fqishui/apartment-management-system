package com.apartment.recommendation.algorithm;

import com.apartment.recommendation.dto.RoomCandidate;
import com.apartment.recommendation.dto.RoomRecommendRequest;
import com.apartment.recommendation.vo.RoomRecommendationVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于内容特征的多维加权推荐算法。
 * 综合得分 S = Σ(wᵢ × Sᵢ) / Σwᵢ，只把用户实际设置的偏好维度计入分母，
 * 未设置的维度既不加权也不占分母，避免“没提要求反被倒扣分”。
 */
@Component
public class WeightedRecommendationAlgorithm {

    private final RoomFeatureExtractor featureExtractor;

    public WeightedRecommendationAlgorithm(RoomFeatureExtractor featureExtractor) {
        this.featureExtractor = featureExtractor;
    }

    /**
     * 计算单个候选房源的匹配得分。
     *
     * @param candidate 候选房源
     * @param request   已由业务层校验过的推荐条件
     */
    public RoomRecommendationVO evaluate(RoomCandidate candidate, RoomRecommendRequest request) {
        RoomFeatureExtractor.RoomFeatures features = new RoomFeatureExtractor.RoomFeatures(
                featureExtractor.extractLayout(candidate.getLayoutDesc()),
                featureExtractor.extractArea(candidate.getLayoutDesc()),
                featureExtractor.extractTags(featureExtractor.mergeDescription(
                        candidate.getPublicDesc(), candidate.getAddressDesc())));

        RoomRecommendationVO.ScoreDetail detail = new RoomRecommendationVO.ScoreDetail();
        List<String> reasons = new ArrayList<>();
        double weightSum = 0.0;
        double weightedSum = 0.0;

        // 维度一：户型
        if (request.getLayout() != null && !request.getLayout().isBlank()) {
            String expected = request.getLayout().trim();
            double layoutScore = scoreLayout(expected, features.getLayout());
            detail.setLayoutScore(round1(layoutScore));
            weightSum += RecommendationWeight.LAYOUT;
            weightedSum += RecommendationWeight.LAYOUT * layoutScore;
            reasons.add(layoutReason(expected, features.getLayout()));
        }

        // 维度二：面积
        if (request.getMinArea() != null || request.getMaxArea() != null) {
            double areaScore = scoreArea(features.getArea(), request.getMinArea(), request.getMaxArea());
            detail.setAreaScore(round1(areaScore));
            weightSum += RecommendationWeight.AREA;
            weightedSum += RecommendationWeight.AREA * areaScore;
            reasons.add(areaReason(features.getArea(), request.getMinArea(), request.getMaxArea(), areaScore));
        }

        // 维度三：楼宇
        if (request.getBuildingId() != null) {
            boolean match = request.getBuildingId().equals(candidate.getBuildingId());
            double buildingScore = match ? 100.0 : 0.0;
            detail.setBuildingScore(round1(buildingScore));
            weightSum += RecommendationWeight.BUILDING;
            weightedSum += RecommendationWeight.BUILDING * buildingScore;
            reasons.add(buildingReason(candidate, match));
        }

        // 维度四：描述特征
        List<RoomFeatureTag> requestedTags = normalizeTags(request.getKeywords());
        if (!requestedTags.isEmpty()) {
            Set<String> roomTags = features.getTags();
            List<String> hitLabels = new ArrayList<>();
            for (RoomFeatureTag tag : requestedTags) {
                if (roomTags.contains(tag.getCode())) {
                    hitLabels.add(tag.getLabel());
                }
            }
            double descriptionScore = hitLabels.size() * 100.0 / requestedTags.size();
            detail.setDescriptionScore(round1(descriptionScore));
            weightSum += RecommendationWeight.DESCRIPTION;
            weightedSum += RecommendationWeight.DESCRIPTION * descriptionScore;
            reasons.add(descriptionReason(requestedTags, hitLabels));
        }

        double overall = weightSum == 0.0 ? 0.0 : weightedSum / weightSum;

        RoomRecommendationVO vo = new RoomRecommendationVO();
        vo.setRoomId(candidate.getRoomId());
        vo.setBuildingId(candidate.getBuildingId());
        vo.setBuildingCode(candidate.getBuildingCode());
        vo.setBuildingName(candidate.getBuildingName());
        vo.setRoomNumber(candidate.getRoomNumber());
        vo.setLayoutDesc(candidate.getLayoutDesc());
        vo.setArea(candidate.getArea());
        vo.setMonthlyRent(candidate.getMonthlyRent());
        vo.setPublicDesc(candidate.getPublicDesc());
        vo.setScore(round1(overall));
        vo.setScoreDetails(detail);
        vo.setReasons(reasons);
        applyLevel(vo, overall);
        return vo;
    }

    /** 户型：完全一致 100 分，不一致 0 分 */
    private double scoreLayout(String expected, String actual) {
        if (actual == null || actual.isBlank()) {
            return 0.0;
        }
        return expected.equals(actual) ? 100.0 : 0.0;
    }

    /**
     * 面积：落在区间内 100 分；超出区间按偏差扣分，每偏差 τ 平方米扣 50 分，最低 0 分。
     * 面积缺失时记 0 分，但该维度仍计入分母（用户确实提了面积要求）。
     */
    private double scoreArea(Double area, Integer minArea, Integer maxArea) {
        if (area == null) {
            return 0.0;
        }
        boolean hasMin = minArea != null;
        boolean hasMax = maxArea != null;
        if (hasMin && hasMax) {
            if (area >= minArea && area <= maxArea) {
                return 100.0;
            }
            double deviation = area < minArea ? minArea - area : area - maxArea;
            return Math.max(0.0, 100.0 - deviation / RecommendationWeight.AREA_TOLERANCE * 50.0);
        }
        if (hasMin) {
            return area >= minArea ? 100.0
                    : Math.max(0.0, 100.0 - (minArea - area) / RecommendationWeight.AREA_TOLERANCE * 50.0);
        }
        return area <= maxArea ? 100.0
                : Math.max(0.0, 100.0 - (area - maxArea) / RecommendationWeight.AREA_TOLERANCE * 50.0);
    }

    /** 关键词去重并转为标签编码，非法编码由业务层提前拦截 */
    private List<RoomFeatureTag> normalizeTags(List<String> keywords) {
        List<RoomFeatureTag> tags = new ArrayList<>();
        if (keywords == null) {
            return tags;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String code : keywords) {
            RoomFeatureTag tag = RoomFeatureTag.fromCode(code);
            if (tag != null && seen.add(tag.getCode())) {
                tags.add(tag);
            }
        }
        return tags;
    }

    private String layoutReason(String expected, String actual) {
        if (actual == null || actual.isBlank()) {
            return "房源未标注户型，户型维度记 0 分";
        }
        if (actual.equals(expected)) {
            return "户型为" + actual + "，与期望一致";
        }
        return "户型为" + actual + "，与期望的" + expected + "不同";
    }

    private String areaReason(Double area, Integer minArea, Integer maxArea, double areaScore) {
        if (area == null) {
            return "房源资料未标注面积，面积维度记 0 分";
        }
        String areaText = formatNumber(area) + "㎡";
        if (areaScore >= 100.0) {
            if (minArea != null && maxArea != null) {
                return "面积 " + areaText + "，处于期望的 " + minArea + "~" + maxArea + "㎡ 区间";
            }
            if (minArea != null) {
                return "面积 " + areaText + "，满足不低于 " + minArea + "㎡ 的期望";
            }
            return "面积 " + areaText + "，满足不高于 " + maxArea + "㎡ 的期望";
        }
        if (minArea != null && maxArea != null) {
            double deviation = area < minArea ? minArea - area : area - maxArea;
            return "面积 " + areaText + " 与期望区间 " + minArea + "~" + maxArea + "㎡ 相差 "
                    + formatNumber(deviation) + "㎡，面积维度得 " + formatNumber(round1(areaScore)) + " 分";
        }
        if (minArea != null) {
            return "面积 " + areaText + " 低于期望下限 " + minArea + "㎡ 共 "
                    + formatNumber(minArea - area) + "㎡，面积维度得 " + formatNumber(round1(areaScore)) + " 分";
        }
        return "面积 " + areaText + " 高于期望上限 " + maxArea + "㎡ 共 "
                + formatNumber(area - maxArea) + "㎡，面积维度得 " + formatNumber(round1(areaScore)) + " 分";
    }

    private String buildingReason(RoomCandidate candidate, boolean match) {
        String label = buildingLabel(candidate);
        return match ? "位于期望的 " + label + "，楼宇维度满分" : "位于 " + label + "，与期望楼宇不同";
    }

    private String buildingLabel(RoomCandidate candidate) {
        if (candidate.getBuildingName() != null && !candidate.getBuildingName().isBlank()) {
            return candidate.getBuildingName();
        }
        return candidate.getBuildingCode() == null ? "未知楼宇" : candidate.getBuildingCode();
    }

    private String descriptionReason(List<RoomFeatureTag> requested, List<String> hitLabels) {
        if (hitLabels.isEmpty()) {
            List<String> labels = new ArrayList<>();
            for (RoomFeatureTag tag : requested) {
                labels.add(tag.getLabel());
            }
            return "未命中期望特征：" + String.join("、", labels);
        }
        return "命中特征 " + String.join("、", hitLabels) + "（" + hitLabels.size() + "/" + requested.size() + "）";
    }

    private void applyLevel(RoomRecommendationVO vo, double score) {
        if (score >= RecommendationWeight.HIGH_LEVEL) {
            vo.setMatchLevel("HIGH");
            vo.setMatchLevelLabel("高度匹配");
        } else if (score >= RecommendationWeight.MEDIUM_LEVEL) {
            vo.setMatchLevel("MEDIUM");
            vo.setMatchLevelLabel("较高匹配");
        } else {
            vo.setMatchLevel("NORMAL");
            vo.setMatchLevelLabel("一般匹配");
        }
    }

    /** 保留 1 位小数，避免前端出现 66.66666666666667 */
    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    /** 整数去掉小数点，56.0 显示为 56 */
    private String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
