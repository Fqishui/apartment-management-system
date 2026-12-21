package com.apartment.recommendation.algorithm;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 房源特征提取：把 layout_desc、public_desc、address_desc 中的文本转换为可参与计算的数据。
 */
@Component
public class RoomFeatureExtractor {

    /** 面积提取：支持 56㎡、56 平方米、56 m² 等写法 */
    private static final Pattern AREA_PATTERN =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:㎡|m²|平方米)");

    /** 从“两室一厅 / 56㎡”中提取户型 */
    public String extractLayout(String layoutDesc) {
        if (layoutDesc == null || layoutDesc.isBlank()) {
            return "";
        }
        int slash = layoutDesc.indexOf('/');
        String head = slash >= 0 ? layoutDesc.substring(0, slash) : layoutDesc;
        return head.trim();
    }

    /** 从“两室一厅 / 56㎡”中提取面积数值，缺失返回 null */
    public Double extractArea(String layoutDesc) {
        if (layoutDesc == null || layoutDesc.isBlank()) {
            return null;
        }
        Matcher matcher = AREA_PATTERN.matcher(layoutDesc);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Double.parseDouble(matcher.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 在描述文本中提取命中的特征标签编码 */
    public Set<String> extractTags(String text) {
        Set<String> tags = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return tags;
        }
        for (RoomFeatureTag tag : RoomFeatureTag.values()) {
            for (String synonym : tag.getSynonyms()) {
                if (text.contains(synonym)) {
                    tags.add(tag.getCode());
                    break;
                }
            }
        }
        return tags;
    }

    /** 合并公开说明与楼宇地址说明，作为描述特征文本 */
    public String mergeDescription(String publicDesc, String addressDesc) {
        String first = publicDesc == null ? "" : publicDesc.trim();
        String second = addressDesc == null ? "" : addressDesc.trim();
        if (first.isEmpty()) {
            return second;
        }
        if (second.isEmpty()) {
            return first;
        }
        return first + "，" + second;
    }

    /** 房源特征集合 */
    public static class RoomFeatures {

        private final String layout;
        private final Double area;
        private final Set<String> tags;

        public RoomFeatures(String layout, Double area, Set<String> tags) {
            this.layout = layout;
            this.area = area;
            this.tags = tags;
        }

        public String getLayout() {
            return layout;
        }

        public Double getArea() {
            return area;
        }

        public Set<String> getTags() {
            return tags;
        }
    }
}
