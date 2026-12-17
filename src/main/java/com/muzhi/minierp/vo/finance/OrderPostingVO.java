package com.muzhi.minierp.vo.finance;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 手动入账或失败重试请求，只接受订单和打开页面时的完结版本。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class OrderPostingVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 9012384512309845123L;

    /**
     * 销售订单 ID
     */
    private Long orderId;

    /**
     * 打开页面时的完结记录版本；已成功入账的重复请求忽略版本并返回原结果
     */
    private Integer version;
}
