package com.apartment.finance.service;

import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.finance.FeeType;
import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.PaymentOrder;
import com.apartment.finance.entity.PaymentRecord;
import com.apartment.finance.mapper.BillMapper;
import com.apartment.finance.mapper.PaymentMapper;
import com.apartment.finance.payment.AlipayPaymentChannel;
import com.apartment.finance.payment.AlipayProperties;
import com.apartment.finance.payment.MockPaymentChannel;
import com.apartment.finance.payment.PaymentChannel;
import com.apartment.finance.vo.PaymentOrderVO;
import com.apartment.finance.vo.PaymentRecordVO;
import com.apartment.finance.vo.PaymentResultVO;
import com.apartment.log.OperationLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 缴费业务：支付的下单与确认、物业线下收款登记、缴费流水与凭证查询。
 * 核心约束：
 * 1. 支付订单 request_key 唯一，同一账单未支付订单直接复用，重复点击不会重复下单；
 * 2. 账单置为已缴使用条件更新，受影响行数为 0 即说明已被缴清，整体回滚；
 * 3. 一个支付订单只生成一条缴费流水（order_id 唯一）；
 * 4. 真实渠道（支付宝）的订单只能由平台异步通知置为已缴，前端确认接口对其无效。
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final String MODULE_FINANCE = "FINANCE";
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_CREATED = "CREATED";
    private static final String STATUS_PAID = "PAID";
    private static final String CHANNEL_MOCK = "MOCK";
    private static final String CHANNEL_ALIPAY = "ALIPAY";
    private static final String METHOD_MOCK = "MOCK";
    private static final String METHOD_ALIPAY = "ALIPAY";
    private static final String METHOD_OFFLINE = "OFFLINE";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PaymentMapper paymentMapper;
    private final BillMapper billMapper;
    private final OperationLogMapper operationLogMapper;
    private final MockPaymentChannel mockChannel;
    private final AlipayProperties alipayProperties;
    private final Optional<AlipayPaymentChannel> alipayChannel;

    public PaymentService(PaymentMapper paymentMapper, BillMapper billMapper,
                          OperationLogMapper operationLogMapper, MockPaymentChannel mockChannel,
                          AlipayProperties alipayProperties, Optional<AlipayPaymentChannel> alipayChannel) {
        this.paymentMapper = paymentMapper;
        this.billMapper = billMapper;
        this.operationLogMapper = operationLogMapper;
        this.mockChannel = mockChannel;
        this.alipayProperties = alipayProperties;
        this.alipayChannel = alipayChannel;
    }

    // ------------------------------------------------------------------
    // 业主端：发起支付
    // ------------------------------------------------------------------
    /**
     * 发起支付：校验账单归属与状态后生成支付订单。
     * 支付宝渠道启用时返回收银台表单，未启用则保持模拟支付流程；
     * 已有未支付订单或相同 requestKey 的请求直接复用，保证幂等。
     */
    @Transactional
    public PaymentOrderVO pay(Long ownerId, Long billId, String requestKey, String terminal) {
        Bill bill = billMapper.findById(billId);
        if (bill == null || !ownerId.equals(bill.getOwnerId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在");
        }
        if (!STATUS_PENDING.equals(bill.getBillStatus())) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "PAID".equals(bill.getBillStatus()) ? "账单已缴清" : "该账单已作废，不能支付");
        }

        PaymentChannel channel = activeChannel();
        PaymentOrder order = null;
        String key = requestKey == null || requestKey.trim().isEmpty() ? null : requestKey.trim();
        if (key != null) {
            PaymentOrder existing = paymentMapper.findOrderByRequestKey(key);
            if (existing != null) {
                if (!billId.equals(existing.getBillId()) || !ownerId.equals(existing.getOwnerId())) {
                    throw new BusinessException(ResultCode.CONFLICT, "支付请求标识已被占用，请重新发起支付");
                }
                if (!STATUS_CREATED.equals(existing.getOrderStatus())) {
                    throw new BusinessException(ResultCode.CONFLICT, "该支付请求已处理完成");
                }
                order = existing;
            }
        }
        if (order == null) {
            PaymentOrder candidate = paymentMapper.findCreatedOrderByBill(billId);
            // 渠道切换后不复用其它渠道的未支付订单，避免订单渠道与支付流水不一致
            if (candidate != null && channel.code().equals(candidate.getChannel())) {
                order = candidate;
            }
        }
        if (order == null) {
            order = new PaymentOrder();
            order.setOrderNo(prefixOf(channel) + LocalDateTime.now().format(STAMP) + randomDigits());
            order.setBillId(billId);
            order.setOwnerId(ownerId);
            order.setAmount(bill.getAmount());
            order.setChannel(channel.code());
            order.setOrderStatus(STATUS_CREATED);
            order.setRequestKey(key == null ? "AUTO-" + UUID.randomUUID() : key);
            try {
                paymentMapper.insertOrder(order);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(ResultCode.CONFLICT, "支付请求重复提交，请刷新后重试");
            }
        }

        PaymentOrderVO vo = toOrderVO(order, bill.getBillNo());
        vo.setPayForm(channel.createPayForm(order, bill, terminal));
        return vo;
    }

    // ------------------------------------------------------------------
    // 业主端：确认支付（仅模拟渠道）
    // ------------------------------------------------------------------
    @Transactional
    public PaymentResultVO confirm(Long ownerId, String orderNo) {
        PaymentOrder order = paymentMapper.findOrderByNo(orderNo);
        if (order == null || !ownerId.equals(order.getOwnerId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "支付订单不存在");
        }
        // 真实渠道必须由平台异步通知确认，禁止前端直接把订单改成已支付
        if (!CHANNEL_MOCK.equals(order.getChannel())) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "该订单需在支付宝收银台完成支付，请以平台通知为准");
        }
        if (!STATUS_CREATED.equals(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "订单状态已变更，不能重复确认支付");
        }
        LocalDateTime paidAt = LocalDateTime.now();
        if (paymentMapper.markOrderPaid(order.getId(), paidAt) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "订单状态已变更，请刷新后重试");
        }
        // 账单条件更新：已被缴清时受影响行数为 0，抛业务异常整体回滚
        if (billMapper.markPaid(order.getBillId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单已缴清");
        }

        PaymentRecord record = new PaymentRecord();
        record.setOrderId(order.getId());
        record.setBillId(order.getBillId());
        record.setOwnerId(order.getOwnerId());
        record.setAmount(order.getAmount());
        record.setRecordNo("PR" + LocalDateTime.now().format(STAMP) + randomDigits());
        record.setPayMethod(METHOD_MOCK);
        record.setPaidAt(paidAt);
        paymentMapper.insertRecord(record);
        return toResultVO(record);
    }

    // ------------------------------------------------------------------
    // 支付宝异步通知：唯一可以把真实渠道订单置为已缴的入口
    // ------------------------------------------------------------------
    /**
     * 回调确认支付。幂等设计：重复通知不会重复入账，已支付订单直接返回。
     * 金额以本地订单为准，回调金额不一致视为异常数据，交由调用方返回 failure。
     */
    @Transactional
    public void confirmAlipay(String orderNo, String tradeNo, BigDecimal totalAmount) {
        PaymentOrder order = paymentMapper.findOrderByNo(orderNo);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "支付订单不存在");
        }
        if (!CHANNEL_ALIPAY.equals(order.getChannel())) {
            throw new BusinessException(ResultCode.CONFLICT, "订单渠道与回调渠道不一致");
        }
        if (totalAmount == null || order.getAmount().compareTo(totalAmount) != 0) {
            throw new BusinessException(ResultCode.CONFLICT, "回调金额与订单金额不一致");
        }
        if (STATUS_PAID.equals(order.getOrderStatus())) {
            return;
        }

        LocalDateTime paidAt = LocalDateTime.now();
        if (paymentMapper.markOrderPaid(order.getId(), paidAt) != 1) {
            // 并发重复通知：已有其它线程完成入账
            PaymentOrder latest = paymentMapper.findOrderByNo(orderNo);
            if (latest != null && STATUS_PAID.equals(latest.getOrderStatus())) {
                return;
            }
            throw new BusinessException(ResultCode.CONFLICT, "订单状态已变更，无法确认支付");
        }
        if (billMapper.markPaid(order.getBillId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单状态已变更，请人工核对");
        }

        PaymentRecord record = new PaymentRecord();
        record.setOrderId(order.getId());
        record.setBillId(order.getBillId());
        record.setOwnerId(order.getOwnerId());
        record.setAmount(order.getAmount());
        record.setRecordNo("PR" + paidAt.format(STAMP) + randomDigits());
        record.setPayMethod(METHOD_ALIPAY);
        record.setPaidAt(paidAt);
        // 支付宝交易号写入备注，便于对账时回查
        record.setRemark(tradeNo == null ? null : "支付宝交易号 " + tradeNo);
        paymentMapper.insertRecord(record);
    }

    /** 当前生效渠道编码，供前端切换支付提示文案 */
    public String currentChannelCode() {
        return activeChannel().code();
    }

    /**
     * 查询支付订单状态：前端从收银台返回后轮询这里。
     * 没有公网回调时，主动向支付宝查询交易状态并完成入账（回调与查询两条路都幂等）。
     */
    @Transactional
    public PaymentOrderVO orderStatus(Long ownerId, String orderNo) {
        PaymentOrder order = paymentMapper.findOrderByNo(orderNo);
        if (order == null || !ownerId.equals(order.getOwnerId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "支付订单不存在");
        }
        if (STATUS_CREATED.equals(order.getOrderStatus()) && CHANNEL_ALIPAY.equals(order.getChannel())
                && alipayChannel.isPresent() && alipayProperties.complete()) {
            AlipayPaymentChannel.TradeState state = alipayChannel.get().query(order.getOrderNo());
            if (state != null && ("TRADE_SUCCESS".equals(state.getStatus())
                    || "TRADE_FINISHED".equals(state.getStatus()))) {
                try {
                    confirmAlipay(order.getOrderNo(), state.getTradeNo(), state.getAmount());
                } catch (BusinessException e) {
                    log.warn("主动查询入账未成功 orderNo={}：{}", orderNo, e.getMessage());
                }
                order = paymentMapper.findOrderByNo(orderNo);
            }
        }
        return toOrderVO(order, null);
    }

    // ------------------------------------------------------------------
    // 物业端：线下收款登记
    // ------------------------------------------------------------------
    @Transactional
    public PaymentResultVO offline(Long operatorId, Long billId, String remark) {
        Bill bill = billMapper.findById(billId);
        if (bill == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在");
        }
        if (!STATUS_PENDING.equals(bill.getBillStatus())) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "PAID".equals(bill.getBillStatus()) ? "账单已缴清" : "该账单已作废，不能登记收款");
        }

        LocalDateTime paidAt = LocalDateTime.now();
        // 线下收款没有前端幂等键，直接生成已支付的订单，保证账单与流水可以互相溯源
        PaymentOrder order = new PaymentOrder();
        order.setOrderNo("OFF" + LocalDateTime.now().format(STAMP) + randomDigits());
        order.setBillId(bill.getId());
        order.setOwnerId(bill.getOwnerId());
        order.setAmount(bill.getAmount());
        order.setChannel(CHANNEL_MOCK);
        order.setOrderStatus("PAID");
        order.setRequestKey("OFFLINE-" + UUID.randomUUID());
        order.setPaidAt(paidAt);
        try {
            paymentMapper.insertOrder(order);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ResultCode.CONFLICT, "线下收款登记冲突，请刷新后重试");
        }

        if (billMapper.markPaid(bill.getId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单已缴清");
        }

        PaymentRecord record = new PaymentRecord();
        record.setOrderId(order.getId());
        record.setBillId(bill.getId());
        record.setOwnerId(bill.getOwnerId());
        record.setAmount(bill.getAmount());
        record.setRecordNo("PR" + LocalDateTime.now().format(STAMP) + randomDigits());
        record.setPayMethod(METHOD_OFFLINE);
        record.setPaidAt(paidAt);
        record.setOperatorId(operatorId);
        record.setRemark(remark);
        paymentMapper.insertRecord(record);

        operationLogMapper.insert(operatorId, MODULE_FINANCE, "OFFLINE_PAYMENT", bill.getId(), "SUCCESS");
        return toResultVO(record);
    }

    // ------------------------------------------------------------------
    // 缴费流水与凭证
    // ------------------------------------------------------------------
    public PageResult<PaymentRecordVO> ownerPage(Long ownerId, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = paymentMapper.countForOwner(ownerId);
        List<PaymentRecordVO> list = paymentMapper.pageForOwner(ownerId, (page - 1) * size, size);
        list.forEach(this::fillFeeTypeName);
        return new PageResult<>(total, page, size, list);
    }

    public PageResult<PaymentRecordVO> operatorPage(String keyword, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        String keywordValue = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
        long total = paymentMapper.countForAny(keywordValue);
        List<PaymentRecordVO> list = paymentMapper.pageForAny(keywordValue, (page - 1) * size, size);
        list.forEach(this::fillFeeTypeName);
        return new PageResult<>(total, page, size, list);
    }

    /**
     * 缴费凭证详情：仅供业主本人查看，归属不符按不存在处理。
     */
    public PaymentRecordVO receipt(Long ownerId, String recordNo) {
        PaymentRecordVO vo = paymentMapper.findRecordByNo(recordNo);
        if (vo == null || !ownerId.equals(vo.getOwnerId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "缴费记录不存在");
        }
        fillFeeTypeName(vo);
        return vo;
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------
    private PaymentOrderVO toOrderVO(PaymentOrder order, String billNo) {
        PaymentOrderVO vo = new PaymentOrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setBillNo(billNo);
        vo.setAmount(order.getAmount());
        vo.setChannel(order.getChannel());
        vo.setOrderStatus(order.getOrderStatus());
        return vo;
    }

    /** 当前生效渠道：支付宝配置齐全时走支付宝，否则回落到模拟渠道 */
    private PaymentChannel activeChannel() {
        boolean alipayReady = alipayChannel.isPresent() && alipayProperties.complete();
        if (alipayReady) {
            return alipayChannel.get();
        }
        return mockChannel;
    }

    private String prefixOf(PaymentChannel channel) {
        return CHANNEL_ALIPAY.equals(channel.code()) ? "AP" : CHANNEL_MOCK;
    }

    private PaymentResultVO toResultVO(PaymentRecord record) {
        PaymentResultVO vo = new PaymentResultVO();
        vo.setRecordNo(record.getRecordNo());
        vo.setPaidAt(record.getPaidAt());
        vo.setAmount(record.getAmount());
        return vo;
    }

    private void fillFeeTypeName(PaymentRecordVO vo) {
        vo.setFeeTypeName(FeeType.labelOf(vo.getFeeType()));
    }

    private String randomDigits() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000));
    }
}
