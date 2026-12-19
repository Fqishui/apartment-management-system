package com.apartment.statistics.vo;

import lombok.Data;

@Data
public class ExportResultVO {

    private Long exportId;
    private String fileToken;
    private String fileName;
    private Integer recordCount;
}
