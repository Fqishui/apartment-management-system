package com.apartment.access.mapper;

import com.apartment.access.entity.CheckinVoucher;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 入住凭证（checkin_voucher）。
 * 凭证编号由入住编号派生，天然唯一；退房办结只置为失效，不删除历史。
 */
public interface VoucherMapper {

    @Insert("INSERT INTO checkin_voucher (stay_id, voucher_code, file_key, voucher_status) "
            + "VALUES (#{stayId}, #{voucherCode}, #{fileKey}, 'VALID')")
    int insert(@Param("stayId") Long stayId,
               @Param("voucherCode") String voucherCode,
               @Param("fileKey") String fileKey);

    @Select("SELECT * FROM checkin_voucher WHERE stay_id = #{stayId} ORDER BY id DESC LIMIT 1")
    CheckinVoucher findByStay(@Param("stayId") Long stayId);

    /**
     * 退房办结时作废凭证，保留记录供核查。
     */
    @Update("UPDATE checkin_voucher SET voucher_status = 'INVALID', expire_at = NOW() "
            + "WHERE stay_id = #{stayId} AND voucher_status = 'VALID'")
    int invalidateByStay(@Param("stayId") Long stayId);

    @Select("SELECT COUNT(*) FROM checkin_voucher WHERE stay_id = #{stayId} AND voucher_status = 'VALID'")
    long countValidByStay(@Param("stayId") Long stayId);
}
