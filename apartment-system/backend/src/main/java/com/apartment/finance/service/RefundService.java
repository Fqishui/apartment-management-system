package com.apartment.finance.service;

import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.finance.FeeType;
import com.apartment.finance.dto.RefundApplyRequest;
import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.PaymentOrder;
import com.apartment.finance.entity.RefundRecord;
import com.apartment.finance.entity.RefundRequest;
import com.apartment.finance.mapper.BillMapper;
import com.apartment.finance.mapper.PaymentMapper;
import com.apartment.finance.mapper.RefundMapper;
import com.apartment.finance.payment.AlipayPaymentChannel;
import com.apartment.finance.vo.RefundApplyResultVO;
import com.apartment.finance.vo.RefundResultVO;
import com.apartment.finance.vo.RefundVO;
import com.apartment.log.OperationLogMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 退款（退费）业务：业主申请、物业审批，整单全额退款。
 * 核心约束：
 * 1. 只有已缴清（PAID）的账单可以申请退款，申请时账单置为 REFUNDING；
 * 2. 同一账单同时只允许一条待审批申请，条件更新 + 唯一键双重保证；
 * 3. 退款凭证号 refund_no 唯一，退款流水只增不改；
 * 4. 驳回后账单回到 PAID，可以再次申请退款；已退款（REFUNDED）为终态。
 */
@Service
public class RefundService {

    private static final String MODULE_FINANCE = "FINANCE";
    private static final String STATUS_PENDING = "PENDING";
    private static final String BILL_PAID = "PAID";
    private static final String BILL_REFUNDING = "REFUNDING";
    private static final String BILL_REFUNDED = "REFUNDED";
    private static final String METHOD_MOCK = "MOCK";
    private static final String METHOD_ALIPAY = "ALIPAY";
    private static final String CHANNEL_ALIPAY = "ALIPAY";
    private static final DateTimeFormatter STAMP_MILLIS = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final RefundMapper refundMapper;
    private final BillMapper billMapper;
    private final PaymentMapper paymentMapper;
    private final OperationLogMapper operationLogMapper;
    private final Optional<AlipayPaymentChannel> alipayChannel;

    public RefundService(RefundMapper refundMapper, BillMapper billMapper, PaymentMapper paymentMapper,
                         OperationLogMapper operationLogMapper, Optional<AlipayPaymentChannel> alipayChannel) {
        this.refundMapper = refundMapper;
        this.billMapper = billMapper;
        this.paymentMapper = paymentMapper;
        this.operationLogMapper = operationLogMapper;
        this.alipayChannel = alipayChannel;
    }

    // ------------------------------------------------------------------
    // 业主端：提交退款申请
    // ------------------------------------------------------------------
    /**
     * 业主提交整单退款申请：不属于本人的账单按不存在处理，避免泄露他人账务。
     * 相同 requestKey 的重复提交直接复用已有申请，保证前端重试幂等。
     */
    @Transactional
    public RefundApplyResultVO apply(Long ownerId, Long billId, RefundApplyRequest request) {
        Bill bill = billMapper.findById(billId);
        if (bill == null || !ownerId.equals(bill.getOwnerId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在");
        }

        String key = trim(request.getRequestKey());
        if (key != null) {
            RefundRequest existing = refundMapper.findByRequestKey(key);
            if (existing != null) {
                if (!billId.equals(existing.getBillId()) || !ownerId.equals(existing.getOwnerId())) {
                    throw new BusinessException(ResultCode.CONFLICT, "退款请求标识已被占用，请重新提交申请");
                }
                return toApplyVO(existing);
            }
        }

        if (BILL_REFUNDED.equals(bill.getBillStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "账单已退款完成，不能重复申请");
        }
        if (BILL_REFUNDING.equals(bill.getBillStatus()) || refundMapper.countPending(billId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该账单已有待审批的退款申请");
        }
        if (!BILL_PAID.equals(bill.getBillStatus())) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "CANCELLED".equals(bill.getBillStatus()) ? "该账单已作废，不能申请退款" : "只有已缴清的账单可以申请退款");
        }
        String reason = trim(request.getReason());
        if (reason == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "退款原因不能为空");
        }

        // 条件更新：PAID -> REFUNDING，受影响行数为 0 说明账单已被并发处理
        if (billMapper.markRefunding(billId) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单状态已变更，请刷新后重试");
        }

        LocalDateTime appliedAt = LocalDateTime.now();
        RefundRequest entity = new RefundRequest();
        entity.setRequestNo("RR" + appliedAt.format(STAMP_MILLIS) + randomDigits());
        entity.setBillId(billId);
        entity.setOwnerId(ownerId);
        entity.setPaymentOrderId(refundMapper.findPaidOrderId(billId));
        entity.setAmount(bill.getAmount());
        entity.setReason(reason);
        entity.setRequestStatus(STATUS_PENDING);
        entity.setRequestKey(key == null ? "AUTO-" + UUID.randomUUID() : key);
        try {
            refundMapper.insertRequest(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ResultCode.CONFLICT, "退款申请重复提交，请刷新后重试");
        }

        RefundApplyResultVO vo = new RefundApplyResultVO();
        vo.setRequestNo(entity.getRequestNo());
        vo.setRequestStatus(entity.getRequestStatus());
        vo.setAmount(entity.getAmount());
        vo.setAppliedAt(appliedAt);
        return vo;
    }

    /**
     * 业主查看自己的退款申请列表。
     */
    public PageResult<RefundVO> ownerPage(Long ownerId, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = refundMapper.countForOwner(ownerId);
        List<RefundVO> list = refundMapper.pageForOwner(ownerId, (page - 1) * size, size);
        list.forEach(this::fillFeeTypeName);
        return new PageResult<>(total, page, size, list);
    }

    // ------------------------------------------------------------------
    // 物业端 / 管理端
    // ------------------------------------------------------------------
    public PageResult<RefundVO> operatorPage(String status, String keyword, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        String statusValue = trim(status);
        String keywordValue = trim(keyword);
        long total = refundMapper.countForAny(statusValue, keywordValue);
        List<RefundVO> list = refundMapper.pageForAny(statusValue, keywordValue, (page - 1) * size, size);
        list.forEach(this::fillFeeTypeName);
        return new PageResult<>(total, page, size, list);
    }

    public PageResult<RefundVO> adminPage(String status, String keyword, int pageNum, int pageSize) {
        return operatorPage(status, keyword, pageNum, pageSize);
    }

    /**
     * 审批通过：申请置为已通过、账单置为已退款、生成退款流水，三步在同一事务内完成。
     */
    @Transactional
    public RefundResultVO approve(Long operatorId, Long id) {
        RefundRequest request = refundMapper.findById(id);
        if (request == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退款申请不存在");
        }
        if (!STATUS_PENDING.equals(request.getRequestStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该退款申请已处理，不能重复审批");
        }
        LocalDateTime auditedAt = LocalDateTime.now();
        if (refundMapper.approveRequest(id, operatorId, auditedAt) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "退款申请状态已变更，请刷新后重试");
        }
        if (billMapper.markRefunded(request.getBillId(), auditedAt) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单状态已变更，请刷新后重试");
        }

        // 退款渠道跟随原支付渠道：支付宝支付的账单必须先调用平台退款，失败则整体回滚
        Long paidOrderId = refundMapper.findPaidOrderId(request.getBillId());
        PaymentOrder paidOrder = paidOrderId == null ? null : paymentMapper.findById(paidOrderId);
        boolean alipayPaid = paidOrder != null && CHANNEL_ALIPAY.equals(paidOrder.getChannel());
        if (alipayPaid) {
            alipayChannel.ifPresent(channel -> channel.refund(paidOrder.getOrderNo(), request.getAmount()));
        }

        RefundRecord record = new RefundRecord();
        record.setRefundNo("RF" + auditedAt.format(STAMP_MILLIS) + randomDigits());
        record.setRequestId(id);
        record.setBillId(request.getBillId());
        record.setOwnerId(request.getOwnerId());
        record.setAmount(request.getAmount());
        record.setRefundMethod(alipayPaid ? METHOD_ALIPAY : METHOD_MOCK);
        record.setRefundedAt(auditedAt);
        record.setOperatorId(operatorId);
        try {
            refundMapper.insertRecord(record);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ResultCode.CONFLICT, "退款流水已存在，请刷新后重试");
        }

        operationLogMapper.insert(operatorId, MODULE_FINANCE, "APPROVE_REFUND", id, "SUCCESS");
        RefundResultVO vo = new RefundResultVO();
        vo.setRefundNo(record.getRefundNo());
        vo.setRefundedAt(record.getRefundedAt());
        vo.setAmount(record.getAmount());
        return vo;
    }

    /**
     * 驳回申请：写入审批意见，账单由退款中恢复为已缴清。
     */
    @Transactional
    public boolean reject(Long operatorId, Long id, String remark) {
        RefundRequest request = refundMapper.findById(id);
        if (request == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退款申请不存在");
        }
        if (!STATUS_PENDING.equals(request.getRequestStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该退款申请已处理，不能重复审批");
        }
        LocalDateTime auditedAt = LocalDateTime.now();
        if (refundMapper.rejectRequest(id, operatorId, trim(remark), auditedAt) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "退款申请状态已变更，请刷新后重试");
        }
        if (billMapper.markPaidBack(request.getBillId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单状态已变更，请刷新后重试");
        }
        operationLogMapper.insert(operatorId, MODULE_FINANCE, "REJECT_REFUND", id, "SUCCESS");
        return true;
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------
    private RefundApplyResultVO toApplyVO(RefundRequest request) {
        RefundApplyResultVO vo = new RefundApplyResultVO();
        vo.setRequestNo(request.getRequestNo());
        vo.setRequestStatus(request.getRequestStatus());
        vo.setAmount(request.getAmount());
        vo.setAppliedAt(request.getCreatedAt());
        return vo;
    }

    private void fillFeeTypeName(RefundVO vo) {
        vo.setFeeTypeName(FeeType.labelOf(vo.getFeeType()));
    }

    private String randomDigits() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(100, 1000));
    }

    private String trim(String text) {
        return text == null || text.trim().isEmpty() ? null : text.trim();
    }
}
