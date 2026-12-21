package com.apartment.recommendation.vo;

import java.util.List;

/**
 * 推荐结果集合。
 */
public class RecommendationResultVO {

    /** 本次返回的推荐条数 */
    private int total;

    /** 参与评分的候选房源数 */
    private int candidateCount;

    private List<RoomRecommendationVO> recommendations;

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getCandidateCount() {
        return candidateCount;
    }

    public void setCandidateCount(int candidateCount) {
        this.candidateCount = candidateCount;
    }

    public List<RoomRecommendationVO> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<RoomRecommendationVO> recommendations) {
        this.recommendations = recommendations;
    }
}
