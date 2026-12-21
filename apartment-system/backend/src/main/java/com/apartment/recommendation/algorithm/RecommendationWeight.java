package com.apartment.recommendation.algorithm;

/**
 * 智能推荐权重与算法参数。
 * 论文中的公式参数必须与本类常量保持一致，调整时需同步修改论文与测试。
 */
public final class RecommendationWeight {

    /** 户型匹配权重 */
    public static final double LAYOUT = 0.35;

    /** 面积匹配权重 */
    public static final double AREA = 0.30;

    /** 楼宇匹配权重 */
    public static final double BUILDING = 0.15;

    /** 房源描述匹配权重 */
    public static final double DESCRIPTION = 0.20;

    /** 面积偏差容忍参数，单位平方米 */
    public static final double AREA_TOLERANCE = 10.0;

    /** 默认返回条数 */
    public static final int DEFAULT_TOP_N = 10;

    /** 返回条数上限 */
    public static final int MAX_TOP_N = 20;

    /** 高度匹配阈值 */
    public static final double HIGH_LEVEL = 85.0;

    /** 较高匹配阈值 */
    public static final double MEDIUM_LEVEL = 70.0;

    private RecommendationWeight() {
    }
}
