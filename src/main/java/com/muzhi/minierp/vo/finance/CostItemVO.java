package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.entity.finance.CostItem;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 成本项配置新增、修改、启停及列表共用模型。
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = CostItem.class, convertGenerate = false)
public class CostItemVO extends CostItem {

    @Serial
    private static final long serialVersionUID = -2422977420169243385L;
}
