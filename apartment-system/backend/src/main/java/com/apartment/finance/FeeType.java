package com.apartment.finance;

import java.util.HashMap;
import java.util.Map;

/**
 * 费用类型：与 fee_rule.fee_type / bill.fee_type 的取值一一对应，并给出中文名称。
 * 避免在 VO 组装时出现裸字符串判断，也避免前端各自维护字典。
 */
public enum FeeType {

    RENT("房租"),
    PROPERTY("物业费"),
    DEPOSIT("押金"),
    WATER("水费"),
    ELECTRIC("电费"),
    PARKING("停车费");

    private static final Map<String, FeeType> BY_CODE = new HashMap<>();

    static {
        for (FeeType type : values()) {
            BY_CODE.put(type.name(), type);
        }
    }

    private final String label;

    FeeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static FeeType of(String code) {
        return code == null ? null : BY_CODE.get(code.trim().toUpperCase());
    }

    /** 费用类型的中文名称，未知编码原样返回，保证页面不至于空白 */
    public static String labelOf(String code) {
        FeeType type = of(code);
        return type == null ? code : type.getLabel();
    }
}
