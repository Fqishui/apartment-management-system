package com.apartment.recommendation.controller;

import com.apartment.common.Result;
import com.apartment.recommendation.dto.RoomRecommendRequest;
import com.apartment.recommendation.service.RoomRecommendationService;
import com.apartment.recommendation.vo.RecommendationResultVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 业主端智能推荐接口。
 * 推荐只做排序展示，不锁房、不占房，业主仍需走原房源申请流程。
 */
@RestController
@RequestMapping("/api/owner/recommendations")
public class RoomRecommendationController {

    private final RoomRecommendationService recommendationService;

    public RoomRecommendationController(RoomRecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    /**
     * 提交偏好条件，返回按匹配度排序的候选房源。
     * 请求体可以为空，但业务层会要求至少设置一项条件。
     */
    @PostMapping("/rooms")
    public Result<RecommendationResultVO> recommend(@RequestBody(required = false) RoomRecommendRequest request) {
        return Result.ok(recommendationService.recommend(request));
    }

    /** 推荐页下拉选项：户型、特征标签、启用楼宇 */
    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.ok(recommendationService.loadOptions());
    }
}
