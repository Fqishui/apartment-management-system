package com.apartment.recommendation.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 单条推荐结果：包含综合得分、四维明细与推荐理由。
 */
public class RoomRecommendationVO {

    private Long roomId;
    private Long buildingId;
    private String buildingCode;
    private String buildingName;
    private String roomNumber;
    private String layoutDesc;
    /** 建筑面积（平方米），收费模块引入，可能为空 */
    private BigDecimal area;
    /** 月租金，收费模块引入，可能为空 */
    private BigDecimal monthlyRent;
    private String publicDesc;

    /** 综合匹配得分 0~100 */
    private double score;

    /** 匹配等级：HIGH / MEDIUM / NORMAL */
    private String matchLevel;

    /** 匹配等级中文说明 */
    private String matchLevelLabel;

    private ScoreDetail scoreDetails;
    private List<String> reasons;

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public Long getBuildingId() {
        return buildingId;
    }

    public void setBuildingId(Long buildingId) {
        this.buildingId = buildingId;
    }

    public String getBuildingCode() {
        return buildingCode;
    }

    public void setBuildingCode(String buildingCode) {
        this.buildingCode = buildingCode;
    }

    public String getBuildingName() {
        return buildingName;
    }

    public void setBuildingName(String buildingName) {
        this.buildingName = buildingName;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getLayoutDesc() {
        return layoutDesc;
    }

    public void setLayoutDesc(String layoutDesc) {
        this.layoutDesc = layoutDesc;
    }

    public String getPublicDesc() {
        return publicDesc;
    }

    public void setPublicDesc(String publicDesc) {
        this.publicDesc = publicDesc;
    }

    public BigDecimal getArea() {
        return area;
    }

    public void setArea(BigDecimal area) {
        this.area = area;
    }

    public BigDecimal getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(BigDecimal monthlyRent) {
        this.monthlyRent = monthlyRent;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public String getMatchLevel() {
        return matchLevel;
    }

    public void setMatchLevel(String matchLevel) {
        this.matchLevel = matchLevel;
    }

    public String getMatchLevelLabel() {
        return matchLevelLabel;
    }

    public void setMatchLevelLabel(String matchLevelLabel) {
        this.matchLevelLabel = matchLevelLabel;
    }

    public ScoreDetail getScoreDetails() {
        return scoreDetails;
    }

    public void setScoreDetails(ScoreDetail scoreDetails) {
        this.scoreDetails = scoreDetails;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }

    /**
     * 四维得分明细；未设置的偏好维度为 null，前端展示为“未设置”。
     */
    public static class ScoreDetail {

        private Double layoutScore;
        private Double areaScore;
        private Double buildingScore;
        private Double descriptionScore;

        public Double getLayoutScore() {
            return layoutScore;
        }

        public void setLayoutScore(Double layoutScore) {
            this.layoutScore = layoutScore;
        }

        public Double getAreaScore() {
            return areaScore;
        }

        public void setAreaScore(Double areaScore) {
            this.areaScore = areaScore;
        }

        public Double getBuildingScore() {
            return buildingScore;
        }

        public void setBuildingScore(Double buildingScore) {
            this.buildingScore = buildingScore;
        }

        public Double getDescriptionScore() {
            return descriptionScore;
        }

        public void setDescriptionScore(Double descriptionScore) {
            this.descriptionScore = descriptionScore;
        }
    }
}
