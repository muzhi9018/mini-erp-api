package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.muzhi.minierp.entity.finance.FundTransaction;
import com.muzhi.minierp.vo.finance.FundTransactionStatVO;
import com.muzhi.minierp.vo.finance.FundTransactionVO;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 公司 CNY 资金来源及处理结果，仅 POSTED 为资金流水，已入账记录只追加更正 Mapper 接口
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
public interface FundTransactionMapper extends BaseMapper<FundTransaction> {

    /**
     * 按账号和请求键串行处理人工提交与并发重试。
     */
    int lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按业务来源类型和 ID 串行处理并发入账与结果核实。
     */
    int lockSource(@Param("type") String type, @Param("sourceId") Long sourceId);

    /**
     * 在写事务内锁定单条资金记录，供更正、退款和待核对处理使用。
     */
    FundTransaction selectForUpdate(@Param("id") Long id);

    /**
     * 按业务来源身份读取唯一处理记录，包含非 POSTED 状态。
     */
    FundTransaction selectBySource(@Param("type") String type, @Param("sourceId") Long sourceId);

    /**
     * 按订单和资金类型读取订单结算唯一记录。
     */
    FundTransaction selectByOrder(@Param("type") String type, @Param("orderId") Long orderId);

    /**
     * 按账号和请求键回查人工提交原结果。
     */
    FundTransaction selectByRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按原记录和更正类型读取冲正或重记记录。
     */
    FundTransaction selectByOriginalAndType(@Param("originalId") Long originalId, @Param("type") String type);

    /**
     * 读取原有效流水关联的全部已入账真实退款记录。
     */
    List<FundTransaction> selectRefunds(@Param("originalId") Long originalId);

    /**
     * 分页查询正式资金流水，仅 POSTED 记录。
     */
    IPage<FundTransactionVO> selectLedgerPage(IPage<FundTransactionVO> page,
            @Param("query") FundTransactionVO query,
            @Param("occurredFrom") OffsetDateTime occurredFrom,
            @Param("occurredTo") OffsetDateTime occurredTo,
            @Param("postedFrom") OffsetDateTime postedFrom,
            @Param("postedTo") OffsetDateTime postedTo);

    /**
     * 按与列表完全相同的筛选条件统计收入、支出、净额及笔数。
     */
    FundTransactionStatVO selectLedgerStat(@Param("query") FundTransactionVO query,
            @Param("occurredFrom") OffsetDateTime occurredFrom,
            @Param("occurredTo") OffsetDateTime occurredTo,
            @Param("postedFrom") OffsetDateTime postedFrom,
            @Param("postedTo") OffsetDateTime postedTo);
}
