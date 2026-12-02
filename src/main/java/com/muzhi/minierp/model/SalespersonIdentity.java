package com.muzhi.minierp.model;

import com.muzhi.minierp.entity.team.Salesperson;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * {@code SalespersonIdentity}: 销售员身份
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026/12/2 16:19
 */
@Setter
@Getter
@AutoMapper(target = Salesperson.class, convertGenerate = false)
public class SalespersonIdentity implements Serializable {

    @Serial
    private static final long serialVersionUID = 6903917330172235230L;

    /**
     * id
     */
    private Long id;

    /**
     * 名称
     */
    private String name;
}
