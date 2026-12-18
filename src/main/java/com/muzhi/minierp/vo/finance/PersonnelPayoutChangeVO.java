package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.PersonnelPayoutChange;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * <p>
 * 人员发放操作及失败历史视图，附带操作人显示名称。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = PersonnelPayoutChange.class)
public class PersonnelPayoutChangeVO extends PersonnelPayoutChange {

    @Serial
    private static final long serialVersionUID = 7128930471283904105L;

    /**
     * 操作人或任务显示名称，自动任务为 SYSTEM。
     */
    private String operatorName;
}
