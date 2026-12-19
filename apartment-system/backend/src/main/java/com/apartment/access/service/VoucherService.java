package com.apartment.access.service;

import com.apartment.access.entity.CheckinVoucher;
import com.apartment.access.entity.FileResource;
import com.apartment.access.mapper.FileResourceMapper;
import com.apartment.access.mapper.VoucherMapper;
import com.apartment.account.entity.ResidentProfile;
import com.apartment.account.mapper.ResidentProfileMapper;
import com.apartment.application.entity.StayRecord;
import com.apartment.application.mapper.StayMapper;
import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import com.apartment.room.entity.Building;
import com.apartment.room.entity.Room;
import com.apartment.room.mapper.BuildingMapper;
import com.apartment.room.mapper.RoomMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 入住凭证：确认入住后签发，业主只能下载本人且仍然有效的凭证。
 */
@Service
public class VoucherService {

    private static final Logger log = LoggerFactory.getLogger(VoucherService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final VoucherMapper voucherMapper;
    private final FileResourceMapper fileResourceMapper;
    private final StayMapper stayMapper;
    private final RoomMapper roomMapper;
    private final BuildingMapper buildingMapper;
    private final ResidentProfileMapper profileMapper;
    private final String baseDir;

    public VoucherService(VoucherMapper voucherMapper, FileResourceMapper fileResourceMapper,
                          StayMapper stayMapper, RoomMapper roomMapper, BuildingMapper buildingMapper,
                          ResidentProfileMapper profileMapper,
                          @Value("${app.file.base-dir:./data/files}") String baseDir) {
        this.voucherMapper = voucherMapper;
        this.fileResourceMapper = fileResourceMapper;
        this.stayMapper = stayMapper;
        this.roomMapper = roomMapper;
        this.buildingMapper = buildingMapper;
        this.profileMapper = profileMapper;
        this.baseDir = baseDir;
    }

    /**
     * 签发凭证：同一入住只签发一次，已有有效凭证时直接返回编号。
     */
    @Transactional
    public String issueForStay(Long stayId, Long ownerId) {
        CheckinVoucher existing = voucherMapper.findByStay(stayId);
        if (existing != null && "VALID".equals(existing.getVoucherStatus())) {
            return existing.getVoucherCode();
        }
        StayRecord stay = stayMapper.findById(stayId);
        if (stay == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }

        String voucherCode = "VCH" + java.time.LocalDate.now().format(DATE)
                + "-" + String.format("%06d", stayId);
        String fileKey = UUID.randomUUID().toString().replace("-", "");
        String fileName = "入住凭证-" + voucherCode + ".html";
        Path path = Paths.get(baseDir, "voucher", fileKey + ".html");
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, renderHtml(stay, voucherCode).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.error("凭证文件写入失败 stayId={}", stayId, e);
            throw new BusinessException(ResultCode.ERROR, "凭证文件生成失败");
        }

        voucherMapper.insert(stayId, voucherCode, fileKey);

        FileResource file = new FileResource();
        file.setFileKey(fileKey);
        file.setOwnerId(ownerId);
        file.setFilePurpose("VOUCHER");
        file.setOriginalName(fileName);
        file.setStoragePath(path.toAbsolutePath().toString());
        fileResourceMapper.insert(file);
        return voucherCode;
    }

    /**
     * 下载凭证：先校验归属，再校验凭证仍然有效。
     */
    public VoucherFile download(Long ownerId, Long stayId) {
        StayRecord stay = stayMapper.findById(stayId);
        if (stay == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }
        if (!stay.getOwnerId().equals(ownerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能下载本人的入住凭证");
        }
        CheckinVoucher voucher = voucherMapper.findByStay(stayId);
        if (voucher == null) {
            throw new BusinessException(ResultCode.CONFLICT, "该入住尚未签发凭证");
        }
        if (!"VALID".equals(voucher.getVoucherStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "凭证已失效，不能下载");
        }

        String fileName = "入住凭证-" + voucher.getVoucherCode() + ".html";
        FileResource file = voucher.getFileKey() == null ? null : fileResourceMapper.findByKey(voucher.getFileKey());
        byte[] bytes = null;
        if (file != null) {
            Path path = Paths.get(file.getStoragePath());
            if (Files.exists(path)) {
                try {
                    bytes = Files.readAllBytes(path);
                } catch (IOException e) {
                    log.warn("读取凭证文件失败，改为即时生成 path={}", path, e);
                }
            }
        }
        if (bytes == null) {
            // 文件被清理时按当前有效记录即时重建，保证凭证仍可核验
            bytes = renderHtml(stay, voucher.getVoucherCode()).getBytes(StandardCharsets.UTF_8);
        }
        return new VoucherFile(fileName, bytes);
    }

    private String renderHtml(StayRecord stay, String voucherCode) {
        Room room = roomMapper.findById(stay.getRoomId());
        Building building = room == null ? null : buildingMapper.findById(room.getBuildingId());
        ResidentProfile profile = profileMapper.findByOwnerId(stay.getOwnerId());

        String ownerName = profile == null ? "-" : profile.getRealName();
        String buildingName = building == null ? "-" : building.getBuildingName();
        String roomNumber = room == null ? "-" : room.getRoomNumber();
        String layoutDesc = room == null || room.getLayoutDesc() == null ? "-" : room.getLayoutDesc();

        return "<!DOCTYPE html>\n"
                + "<html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<title>住宅公寓入住凭证 " + voucherCode + "</title>"
                + "<style>body{font-family:\"Microsoft YaHei\",sans-serif;color:#171717;margin:0;padding:32px;}"
                + ".box{max-width:640px;margin:0 auto;border:1px solid #d4d4d8;border-radius:12px;padding:32px;}"
                + "h1{font-size:20px;margin:0 0 4px;}p.tip{color:#52525b;font-size:13px;margin:0 0 24px;}"
                + "table{width:100%;border-collapse:collapse;font-size:14px;}"
                + "td{padding:10px 0;border-bottom:1px solid #efeff2;}td.k{color:#52525b;width:120px;}"
                + "td.v{font-weight:500;}.foot{margin-top:24px;font-size:12px;color:#71717a;line-height:1.8;}"
                + "</style></head><body><div class=\"box\">"
                + "<h1>住宅公寓入住凭证</h1>"
                + "<p class=\"tip\">本凭证用于入住确认与门禁核验，退房办结后自动失效。</p>"
                + "<table>"
                + "<tr><td class=\"k\">凭证编号</td><td class=\"v\">" + voucherCode + "</td></tr>"
                + "<tr><td class=\"k\">住户姓名</td><td class=\"v\">" + ownerName + "</td></tr>"
                + "<tr><td class=\"k\">楼宇房间</td><td class=\"v\">" + buildingName + " " + roomNumber + "</td></tr>"
                + "<tr><td class=\"k\">户型</td><td class=\"v\">" + layoutDesc + "</td></tr>"
                + "<tr><td class=\"k\">入住日期</td><td class=\"v\">"
                + (stay.getActualCheckinAt() == null ? "-" : stay.getActualCheckinAt().format(SHOW)) + "</td></tr>"
                + "<tr><td class=\"k\">凭证状态</td><td class=\"v\">有效</td></tr>"
                + "</table>"
                + "<div class=\"foot\">签发说明：凭证由系统在完成入住确认后签发，退出时由后台统一作废。<br>"
                + "核验说明：如凭证内容与实际入住信息不一致，以管理系统中的有效入住记录为准。</div>"
                + "</div></body></html>";
    }

    /** 下载结果：文件名 + 文件内容 */
    public static class VoucherFile {

        private final String fileName;
        private final byte[] content;

        public VoucherFile(String fileName, byte[] content) {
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
