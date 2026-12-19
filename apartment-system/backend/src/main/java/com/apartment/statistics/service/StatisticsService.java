package com.apartment.statistics.service;

import com.apartment.access.entity.FileResource;
import com.apartment.access.mapper.FileResourceMapper;
import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.log.OperationLogMapper;
import com.apartment.statistics.dto.StatQuery;
import com.apartment.statistics.entity.ExportRecord;
import com.apartment.statistics.mapper.ExportRecordMapper;
import com.apartment.statistics.mapper.StatisticsMapper;
import com.apartment.statistics.vo.BuildingStatVO;
import com.apartment.statistics.vo.ExportResultVO;
import com.apartment.statistics.vo.OverviewVO;
import com.apartment.statistics.vo.TrendPointVO;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 统计报表与导出。
 * 时间跨度超过 366 天时要求重新选择，导出文件生成后登记导出记录与文件资源。
 */
@Service
public class StatisticsService {

    private static final Logger log = LoggerFactory.getLogger(StatisticsService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_DAYS = 366;

    private final StatisticsMapper statisticsMapper;
    private final ExportRecordMapper exportRecordMapper;
    private final FileResourceMapper fileResourceMapper;
    private final OperationLogMapper operationLogMapper;
    private final String baseDir;

    public StatisticsService(StatisticsMapper statisticsMapper, ExportRecordMapper exportRecordMapper,
                             FileResourceMapper fileResourceMapper, OperationLogMapper operationLogMapper,
                             @Value("${app.file.base-dir:./data/files}") String baseDir) {
        this.statisticsMapper = statisticsMapper;
        this.exportRecordMapper = exportRecordMapper;
        this.fileResourceMapper = fileResourceMapper;
        this.operationLogMapper = operationLogMapper;
        this.baseDir = baseDir;
    }

    public OverviewVO overview(StatQuery query) {
        Range range = resolveRange(query);
        OverviewVO room = statisticsMapper.roomOverview();
        OverviewVO app = statisticsMapper.applicationOverview(range.start, range.end);
        OverviewVO vo = new OverviewVO();
        vo.setTotalRooms(room.getTotalRooms());
        vo.setVacantRooms(room.getVacantRooms());
        vo.setOccupiedRooms(room.getOccupiedRooms());
        vo.setDisabledRooms(room.getDisabledRooms());
        vo.setOccupancyRate(rate(room.getOccupiedRooms(), room.getTotalRooms()));
        vo.setApplications(app.getApplications());
        vo.setPendingApplications(app.getPendingApplications());
        vo.setCheckInCount(statisticsMapper.countCheckIn(range.start, range.end));
        vo.setCheckOutCount(statisticsMapper.countCheckOut(range.start, range.end));
        return vo;
    }

    public List<BuildingStatVO> buildingStats() {
        List<BuildingStatVO> list = statisticsMapper.buildingStats();
        for (BuildingStatVO item : list) {
            item.setOccupancyRate(rate(item.getOccupiedRooms(), item.getTotalRooms()));
        }
        return list;
    }

    public List<TrendPointVO> trend(StatQuery query) {
        Range range = resolveRange(query);
        return statisticsMapper.applicationTrend(range.start, range.end);
    }

    public PageResult<ExportRecord> listExports(Long adminId, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 50);
        long total = exportRecordMapper.countByAdmin(adminId);
        List<ExportRecord> list = exportRecordMapper.listByAdmin(adminId, (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    /**
     * 导出：生成工作簿并写入受控目录，同时登记文件资源与导出记录。
     */
    @Transactional
    public ExportResultVO export(Long adminId, StatQuery query) {
        Range range = resolveRange(query);
        OverviewVO overview = overview(query);
        List<BuildingStatVO> buildings = buildingStats();
        List<Map<String, Object>> rows = statisticsMapper.applicationRows(range.start, range.end);

        String fileName = "统计报表-" + range.startDate.format(DATE) + "-" + range.endDate.format(DATE) + ".xlsx";
        String fileKey = UUID.randomUUID().toString().replace("-", "");
        Path path = Paths.get(baseDir, "report", fileKey + ".xlsx");
        try {
            Files.createDirectories(path.getParent());
            try (Workbook workbook = new XSSFWorkbook();
                 OutputStream out = Files.newOutputStream(path)) {
                writeSummarySheet(workbook, range, overview, buildings);
                writeDetailSheet(workbook, rows);
                workbook.write(out);
            }
        } catch (IOException e) {
            log.error("导出报表写入失败 adminId={}", adminId, e);
            throw new BusinessException(ResultCode.ERROR, "报表文件生成失败");
        }

        FileResource file = new FileResource();
        file.setFileKey(fileKey);
        file.setOwnerId(adminId);
        file.setFilePurpose("REPORT");
        file.setOriginalName(fileName);
        file.setStoragePath(path.toAbsolutePath().toString());
        fileResourceMapper.insert(file);

        ExportRecord record = new ExportRecord();
        record.setAdminId(adminId);
        record.setStatCondition("{\"startDate\":\"" + range.startDate.format(DATE)
                + "\",\"endDate\":\"" + range.endDate.format(DATE) + "\"}");
        record.setDataScope("房间概况 + 楼宇入住 + 申请明细");
        record.setRecordCount(rows.size());
        record.setFileToken(fileKey);
        record.setProcessResult("SUCCESS");
        exportRecordMapper.insert(record);

        operationLogMapper.insert(adminId, "STATISTICS", "EXPORT_REPORT", record.getId(), "SUCCESS");

        ExportResultVO result = new ExportResultVO();
        result.setExportId(record.getId());
        result.setFileToken(fileKey);
        result.setFileName(fileName);
        result.setRecordCount(rows.size());
        return result;
    }

    /**
     * 下载已导出的报表：只允许下载本次管理员自己导出的文件。
     */
    public ReportFile download(Long adminId, String fileToken) {
        FileResource file = fileResourceMapper.findByKey(fileToken);
        if (file == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导出文件不存在");
        }
        if (!"REPORT".equals(file.getFilePurpose())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该文件不是报表文件");
        }
        if (!adminId.equals(file.getOwnerId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能下载本人导出的报表");
        }
        Path path = Paths.get(file.getStoragePath());
        if (!Files.exists(path)) {
            throw new BusinessException(ResultCode.CONFLICT, "导出文件已清理，请重新导出");
        }
        try {
            return new ReportFile(file.getOriginalName(), Files.readAllBytes(path));
        } catch (IOException e) {
            log.error("读取导出文件失败 {}", path, e);
            throw new BusinessException(ResultCode.ERROR, "报表文件读取失败");
        }
    }

    // ---------------- 内部方法 ----------------

    private void writeSummarySheet(Workbook workbook, Range range, OverviewVO overview,
                                   List<BuildingStatVO> buildings) {
        Sheet sheet = workbook.createSheet("汇总");
        CellStyle title = boldStyle(workbook, (short) 14);
        CellStyle header = headerStyle(workbook, (short) 11);

        int r = 0;
        Row titleRow = sheet.createRow(r++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("住宅公寓管理系统 统计报表");
        titleCell.setCellStyle(title);

        Row rangeRow = sheet.createRow(r++);
        rangeRow.createCell(0).setCellValue("统计区间");
        rangeRow.createCell(1).setCellValue(range.startDate.format(DATE) + " 至 " + range.endDate.format(DATE));
        rangeRow.createCell(3).setCellValue("导出时间");
        rangeRow.createCell(4).setCellValue(LocalDateTime.now().format(SHOW));

        r++;
        Row head = sheet.createRow(r++);
        String[] heads = {"房间总数", "空置", "已入住", "停用", "入住率", "区间申请数", "待处理", "新增入住", "退房办结"};
        for (int i = 0; i < heads.length; i++) {
            Cell cell = head.createCell(i);
            cell.setCellValue(heads[i]);
            cell.setCellStyle(header);
        }
        Row data = sheet.createRow(r++);
        data.createCell(0).setCellValue(overview.getTotalRooms());
        data.createCell(1).setCellValue(overview.getVacantRooms());
        data.createCell(2).setCellValue(overview.getOccupiedRooms());
        data.createCell(3).setCellValue(overview.getDisabledRooms());
        data.createCell(4).setCellValue(overview.getOccupancyRate() + "%");
        data.createCell(5).setCellValue(overview.getApplications());
        data.createCell(6).setCellValue(overview.getPendingApplications());
        data.createCell(7).setCellValue(overview.getCheckInCount());
        data.createCell(8).setCellValue(overview.getCheckOutCount());

        r++;
        Row buildingTitle = sheet.createRow(r++);
        buildingTitle.createCell(0).setCellValue("楼宇入住情况");
        buildingTitle.getCell(0).setCellStyle(title);

        Row buildingHead = sheet.createRow(r++);
        String[] bh = {"楼宇", "房间数", "已入住", "入住率"};
        for (int i = 0; i < bh.length; i++) {
            Cell cell = buildingHead.createCell(i);
            cell.setCellValue(bh[i]);
            cell.setCellStyle(header);
        }
        for (BuildingStatVO item : buildings) {
            Row row = sheet.createRow(r++);
            row.createCell(0).setCellValue(item.getBuildingName());
            row.createCell(1).setCellValue(item.getTotalRooms());
            row.createCell(2).setCellValue(item.getOccupiedRooms());
            row.createCell(3).setCellValue(item.getOccupancyRate() + "%");
        }
        for (int i = 0; i < 5; i++) {
            sheet.setColumnWidth(i, 4200);
        }
    }

    private void writeDetailSheet(Workbook workbook, List<Map<String, Object>> rows) {
        Sheet sheet = workbook.createSheet("申请明细");
        CellStyle header = headerStyle(workbook, (short) 11);
        String[] heads = {"申请编号", "申请类型", "业主", "楼宇", "房间", "申请状态", "提交时间"};
        Row head = sheet.createRow(0);
        for (int i = 0; i < heads.length; i++) {
            Cell cell = head.createCell(i);
            cell.setCellValue(heads[i]);
            cell.setCellStyle(header);
        }
        int index = 1;
        for (Map<String, Object> row : rows) {
            Row excelRow = sheet.createRow(index++);
            excelRow.createCell(0).setCellValue(text(row.get("app_id")));
            excelRow.createCell(1).setCellValue("CHECK_IN".equals(text(row.get("app_type"))) ? "入住" : "退房");
            excelRow.createCell(2).setCellValue(text(row.get("owner_name")));
            excelRow.createCell(3).setCellValue(text(row.get("building_name")));
            excelRow.createCell(4).setCellValue(text(row.get("room_number")));
            excelRow.createCell(5).setCellValue(text(row.get("app_status")));
            excelRow.createCell(6).setCellValue(formatTime(row.get("submitted_at")));
        }
        for (int i = 0; i < heads.length; i++) {
            sheet.setColumnWidth(i, i == 6 ? 6200 : 4000);
        }
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String formatTime(Object value) {
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime().format(SHOW);
        }
        if (value instanceof LocalDateTime dt) {
            return dt.format(SHOW);
        }
        return text(value);
    }

    private CellStyle boldStyle(Workbook workbook, short size) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints(size);
        style.setFont(font);
        return style;
    }

    private CellStyle headerStyle(Workbook workbook, short size) {
        CellStyle style = boldStyle(workbook, size);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private double rate(Integer part, Integer total) {
        if (part == null || total == null || total == 0) {
            return 0.0;
        }
        return Math.round(part * 1000.0 / total) / 10.0;
    }

    private Range resolveRange(StatQuery query) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = parseDate(query == null ? null : query.getStartDate(), today.minusDays(29));
        LocalDate endDate = parseDate(query == null ? null : query.getEndDate(), today);
        if (startDate.isAfter(endDate)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "开始日期不能晚于结束日期");
        }
        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (days > MAX_DAYS) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "统计时间跨度不能超过 " + MAX_DAYS + " 天，请重新选择时间范围");
        }
        return new Range(startDate, endDate, startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay());
    }

    private LocalDate parseDate(String text, LocalDate defaultValue) {
        if (text == null || text.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "日期格式应为 yyyy-MM-dd");
        }
    }

    private static class Range {
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final LocalDateTime start;
        private final LocalDateTime end;

        private Range(LocalDate startDate, LocalDate endDate, LocalDateTime start, LocalDateTime end) {
            this.startDate = startDate;
            this.endDate = endDate;
            this.start = start;
            this.end = end;
        }
    }

    /** 下载结果：文件名 + 文件内容 */
    public static class ReportFile {

        private final String fileName;
        private final byte[] content;

        public ReportFile(String fileName, byte[] content) {
            this.fileName = fileName;
            this.content = content;
        }

        public String getFileName() {
            return fileName;
        }

        public byte[] getContent() {
            return content;
        }
    }
}
