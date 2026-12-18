package com.muzhi.minierp.mapper.finance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import com.muzhi.minierp.vo.finance.PersonnelPayoutChangeVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * <p>
 * 人员发放操作历史及失败记录 Mapper 接口。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
public interface PersonnelPayoutChangeMapper extends BaseMapper<PersonnelPayoutChange> {

    /**
     * 按操作人和请求键串行处理人工提交与重试。
     */
    int lockRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按操作人和请求键读取既有主记录或失败记录。
     */
    PersonnelPayoutChange selectByRequest(@Param("userId") Long userId, @Param("requestId") UUID requestId);

    /**
     * 按发放类型和发放单追加历史顺序读取。
     */
    List<PersonnelPayoutChange> selectByPayout(@Param("payoutType") String payoutType,
            @Param("payoutId") Long payoutId);

    /**
     * 判断发放单是否已有成功实付历史。
     */
    int countPaid(@Param("payoutType") String payoutType, @Param("payoutId") Long payoutId);

    /**
     * 读取某发放月全部失败记录。
     */
    List<PersonnelPayoutChangeVO> selectFailuresByMonth(@Param("payoutType") String payoutType,
            @Param("payoutMonth") LocalDate payoutMonth);

    /**
     * 统计某发放月系统自动任务写入的生成失败记录数。
     */
    int countSystemGenerationFailures(@Param("payoutType") String payoutType,
            @Param("payoutMonth") LocalDate payoutMonth);
}
