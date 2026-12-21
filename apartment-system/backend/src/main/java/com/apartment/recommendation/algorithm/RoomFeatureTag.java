package com.apartment.recommendation.algorithm;

import java.util.Arrays;
import java.util.List;

/**
 * 房源特征标签词典。
 * 前端提交标签编码，后端用同义词组匹配房源描述，避免用户输入差异导致漏匹配。
 */
public enum RoomFeatureTag {

    SOUTH("SOUTH", "朝南", Arrays.asList("朝南", "南向", "南北通透")),
    BALCONY("BALCONY", "阳台", Arrays.asList("独立阳台", "阳台", "小阳台")),
    QUIET("QUIET", "安静", Arrays.asList("安静", "环境安静")),
    MARKET("MARKET", "近超市", Arrays.asList("超市", "近园区超市")),
    HIGH_VIEW("HIGH_VIEW", "高层视野", Arrays.asList("高层", "视野好", "视野开阔")),
    KITCHEN("KITCHEN", "独立厨房", Arrays.asList("厨房", "独立厨房")),
    TERRACE("TERRACE", "露台", Arrays.asList("露台", "顶层")),
    SINGLE("SINGLE", "适合单人", Arrays.asList("单人", "适合单人"));

    private final String code;
    private final String label;
    private final List<String> synonyms;

    RoomFeatureTag(String code, String label, List<String> synonyms) {
        this.code = code;
        this.label = label;
        this.synonyms = synonyms;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public List<String> getSynonyms() {
        return synonyms;
    }

    /** 按编码查找标签，不合法返回 null */
    public static RoomFeatureTag fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (RoomFeatureTag tag : values()) {
            if (tag.code.equalsIgnoreCase(code.trim())) {
                return tag;
            }
        }
        return null;
    }
}
