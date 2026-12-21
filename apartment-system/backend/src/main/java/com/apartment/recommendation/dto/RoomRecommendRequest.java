package com.apartment.recommendation.dto;

import java.util.List;

/**
 * 智能推荐请求：偏好只在本次请求中参与计算，不落库。
 */
public class RoomRecommendRequest {

    /** 期望户型，例如 两室一厅；不填表示不限 */
    private String layout;

    /** 期望最小面积，单位平方米 */
    private Integer minArea;

    /** 期望最大面积，单位平方米 */
    private Integer maxArea;

    /** 偏好楼宇编号 */
    private Long buildingId;

    /** 期望房源特征标签编码，例如 SOUTH、BALCONY */
    private List<String> keywords;

    /** 返回条数，默认 10，最大 20 */
    private Integer topN;

    public String getLayout() {
        return layout;
    }

    public void setLayout(String layout) {
        this.layout = layout;
    }

    public Integer getMinArea() {
        return minArea;
    }

    public void setMinArea(Integer minArea) {
        this.minArea = minArea;
    }

    public Integer getMaxArea() {
        return maxArea;
    }

    public void setMaxArea(Integer maxArea) {
        this.maxArea = maxArea;
    }

    public Long getBuildingId() {
        return buildingId;
    }

    public void setBuildingId(Long buildingId) {
        this.buildingId = buildingId;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords;
    }

    public Integer getTopN() {
        return topN;
    }

    public void setTopN(Integer topN) {
        this.topN = topN;
    }
}
