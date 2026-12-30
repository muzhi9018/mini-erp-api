package com.muzhi.minierp.vo.finance;

import com.muzhi.minierp.model.sales.SalesOrderChangeSnapshot;
import com.muzhi.minierp.vo.system.AttachmentVO;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * <p>
 * 完结记录入账前修订历史视图，返回修改前后快照及授权凭证地址。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Getter
@Setter
public class OrderCompletionRevisionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6123890421739056123L;

    private Long id;

    private Long orderId;

    private Long completionId;

    private Integer targetVersion;

    private String action;

    private Long createUser;

    private String creatorName;

    private String operatorRoleCode;

    private OffsetDateTime gmtCreate;

    private SalesOrderChangeSnapshot beforeData;

    private SalesOrderChangeSnapshot afterData;

    /**
     * 修订前公司入账账户名称
     */
    private String beforeAccountTitle;

    /**
     * 修订后公司入账账户名称
     */
    private String afterAccountTitle;

    private List<AttachmentVO> beforeAttachments;

    private List<AttachmentVO> afterAttachments;
}
