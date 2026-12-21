package com.apartment.statistics.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.statistics.dto.StatQuery;
import com.apartment.statistics.entity.ExportRecord;
import com.apartment.statistics.service.StatisticsService;
import com.apartment.statistics.vo.BuildingStatVO;
import com.apartment.statistics.vo.ExportResultVO;
import com.apartment.statistics.vo.OverviewVO;
import com.apartment.statistics.vo.TrendPointVO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 运营端：统计报表与导出。
 */
@RestController
@RequestMapping("/api/operator/statistics")
public class OperatorStatisticsController {

    private final StatisticsService statisticsService;

    public OperatorStatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/overview")
    public Result<OverviewVO> overview(StatQuery query) {
        return Result.ok(statisticsService.overview(query));
    }

    @GetMapping("/buildings")
    public Result<List<BuildingStatVO>> buildings() {
        return Result.ok(statisticsService.buildingStats());
    }

    @GetMapping("/trend")
    public Result<List<TrendPointVO>> trend(StatQuery query) {
        return Result.ok(statisticsService.trend(query));
    }

    @PostMapping("/export")
    public Result<ExportResultVO> export(@RequestBody(required = false) StatQuery query) {
        return Result.ok(statisticsService.export(AuthContext.require().getId(),
                query == null ? new StatQuery() : query));
    }

    @GetMapping("/exports")
    public Result<PageResult<ExportRecord>> exports(@RequestParam(defaultValue = "1") int pageNum,
                                                    @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(statisticsService.listExports(AuthContext.require().getId(), pageNum, pageSize));
    }

    @GetMapping("/exports/{fileToken}/download")
    public ResponseEntity<byte[]> download(@PathVariable String fileToken) {
        StatisticsService.ReportFile file = statisticsService.download(
                AuthContext.require().getId(), fileToken);
        String encoded = URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"report.xlsx\"; filename*=UTF-8''" + encoded)
                .body(file.getContent());
    }
}
