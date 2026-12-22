package com.apartment.finance.vo;

import lombok.Data;

import java.util.List;

/**
 * 批量开单结果：generated 新生成条数，skipped 已存在跳过条数，
 * missingRooms 因缺租金/面积/收费标准而未能开单的房间说明。
 */
@Data
public class GenerateResultVO {

    private int generated;
    private int skipped;
    private int missingCount;
    private List<String> missingRooms;

    public GenerateResultVO() {
    }

    public GenerateResultVO(int generated, int skipped, List<String> missingRooms) {
        this.generated = generated;
        this.skipped = skipped;
        this.missingRooms = missingRooms;
        this.missingCount = missingRooms == null ? 0 : missingRooms.size();
    }
}
