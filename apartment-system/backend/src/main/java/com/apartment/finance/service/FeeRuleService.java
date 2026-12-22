package com.apartment.finance.service;

import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import com.apartment.finance.FeeType;
import com.apartment.finance.dto.FeeRuleSaveRequest;
import com.apartment.finance.entity.FeeRule;
import com.apartment.finance.mapper.FeeRuleMapper;
import com.apartment.finance.vo.FeeRuleVO;
import com.apartment.log.OperationLogMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 收费标准维护：按全局 / 楼宇 / 房间三个粒度设置，按面积或固定金额计费。
 */
@Service
public class FeeRuleService {

    private static final String MODULE_FINANCE = "FINANCE";

    private final FeeRuleMapper feeRuleMapper;
    private final OperationLogMapper operationLogMapper;

    public FeeRuleService(FeeRuleMapper feeRuleMapper, OperationLogMapper operationLogMapper) {
        this.feeRuleMapper = feeRuleMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public List<FeeRuleVO> list(String feeType) {
        List<FeeRuleVO> list = feeRuleMapper.findAll(trim(feeType));
        for (FeeRuleVO vo : list) {
            vo.setFeeTypeName(FeeType.labelOf(vo.getFeeType()));
        }
        return list;
    }

    @Transactional
    public Long create(Long operatorId, FeeRuleSaveRequest request) {
        FeeRule rule = new FeeRule();
        apply(rule, request);
        try {
            feeRuleMapper.insert(rule);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所选楼宇或房间不存在");
        }
        operationLogMapper.insert(operatorId, MODULE_FINANCE, "CREATE_FEE_RULE", rule.getId(), "SUCCESS");
        return rule.getId();
    }

    @Transactional
    public void update(Long operatorId, Long id, FeeRuleSaveRequest request) {
        FeeRule rule = feeRuleMapper.findById(id);
        if (rule == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "收费标准不存在");
        }
        apply(rule, request);
        try {
            feeRuleMapper.update(rule);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所选楼宇或房间不存在");
        }
        operationLogMapper.insert(operatorId, MODULE_FINANCE, "UPDATE_FEE_RULE", id, "SUCCESS");
    }

    @Transactional
    public void changeStatus(Long operatorId, Long id, boolean enabled) {
        if (feeRuleMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "收费标准不存在");
        }
        feeRuleMapper.updateEnabled(id, enabled);
        operationLogMapper.insert(operatorId, MODULE_FINANCE,
                enabled ? "ENABLE_FEE_RULE" : "DISABLE_FEE_RULE", id, "SUCCESS");
    }

    /**
     * 入参校验与字段落值：全局规则不带楼宇/房间，楼宇规则必须选楼宇，房间规则必须选房间。
     */
    private void apply(FeeRule rule, FeeRuleSaveRequest request) {
        FeeType feeType = FeeType.of(request.getFeeType());
        if (feeType == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "费用类型不正确");
        }
        String scope = request.getScopeType() == null ? "" : request.getScopeType().trim().toUpperCase();
        if (!"GLOBAL".equals(scope) && !"BUILDING".equals(scope) && !"ROOM".equals(scope)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "适用范围只能是 GLOBAL、BUILDING 或 ROOM");
        }
        if ("BUILDING".equals(scope) && request.getBuildingId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "按楼宇设置收费标准时必须选择楼宇");
        }
        if ("ROOM".equals(scope) && request.getRoomId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "按房间设置收费标准时必须选择房间");
        }
        String calcMode = request.getCalcMode() == null || request.getCalcMode().trim().isEmpty()
                ? "FIXED" : request.getCalcMode().trim().toUpperCase();
        if (!"FIXED".equals(calcMode) && !"BY_AREA".equals(calcMode)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "计算方式只能是 FIXED 或 BY_AREA");
        }

        rule.setFeeType(feeType.name());
        rule.setName(request.getName().trim());
        rule.setScopeType(scope);
        rule.setBuildingId("GLOBAL".equals(scope) ? null : request.getBuildingId());
        rule.setRoomId("ROOM".equals(scope) ? request.getRoomId() : null);
        rule.setUnitPrice(request.getUnitPrice());
        rule.setCalcMode(calcMode);
        rule.setEnabled(request.getEnabled() == null || request.getEnabled());
        rule.setRemark(request.getRemark());
    }

    private String trim(String text) {
        return text == null || text.trim().isEmpty() ? null : text.trim();
    }
}
