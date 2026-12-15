package com.muzhi.minierp.controller.team;

import com.muzhi.minierp.enums.TeamEnum;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.vo.team.SalespersonVO;
import com.muzhi.minierp.vo.team.TeamAccountBindingVO;
import com.muzhi.minierp.vo.team.TeamProfileQueryVO;

import java.math.BigDecimal;

/**
 * <p>
 * 团队档案 HTTP 边界的分页、文本和比例校验。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
public final class TeamProfileValidation {

    private TeamProfileValidation() {
    }

    /**
     * 规范化首尾 Unicode 空白，姓名不依赖账号或手机号唯一。
     */
    public static String name(String name, String phone, String remark) {
        String normalized = name == null ? null : name.replaceAll("(?U)^\\s+|\\s+$", "");
        Assert.isTrue(normalized == null || normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > 128,
                "team.name-invalid", "姓名或名称不能为空且不能超过128个字符");
        TeamProfileValidation.length(phone, 64);
        TeamProfileValidation.length(remark, 1000);
        return normalized;
    }

    private static void length(String value, int maximum) {
        Assert.isTrue(value != null && value.codePointCount(0, value.length()) > maximum,
                "team.text-too-long", "文本长度不能超过{0}个字符", maximum);
    }

    /**
     * 校验业务档案 ID。
     */
    public static void id(Long id) {
        Assert.isTrue(id == null || id <= 0, "team.id-invalid", "档案 ID 必须大于0");
    }

    /**
     * 校验修改使用的期望版本。
     */
    public static void version(Long id, Integer version) {
        TeamProfileValidation.id(id);
        Assert.isTrue(version == null || version < 0 || version == Integer.MAX_VALUE,
                "team.version-required", "请提交有效的档案版本");
    }

    /**
     * 校验显式的目标状态，避免重复请求反向切换。
     */
    public static void status(String status) {
        TeamEnum.Status value = TeamEnum.Status.ofCode(status);
        Assert.isNull(value, "team.status-invalid", "状态必须为 ENABLED 或 DISABLED");
    }

    /**
     * 校验管理和本人列表的筛选与分页，不从筛选推导本人身份。
     */
    public static void page(TeamProfileQueryVO query, Integer pageNum, Integer pageSize) {
        Assert.isTrue(pageNum == null || pageNum <= 0, "pagination.page-num-invalid", "当前页必须大于0");
        Assert.isTrue(pageSize == null || pageSize <= 0, "pagination.page-size-invalid", "每页数量必须大于0");
        Assert.isTrue(pageSize > 100, "pagination.page-size-too-large", "每页数量不能超过{0}", 100);
        TeamProfileValidation.filters(query.getKeyword(), query.getStatus());
        if (query.getAgentId() != null) {
            TeamProfileValidation.id(query.getAgentId());
        }
    }

    /**
     * 本人列表共用文本与状态校验，但不接收代理 ID。
     */
    public static void myPage(TeamProfileQueryVO query, Integer pageNum, Integer pageSize) {
        TeamProfileQueryVO pagination = new TeamProfileQueryVO();
        TeamProfileValidation.page(pagination, pageNum, pageSize);
        TeamProfileValidation.filters(query.getKeyword(), query.getStatus());
    }

    private static void filters(String keyword, String status) {
        if (status != null) {
            TeamProfileValidation.status(status);
        }
        TeamProfileValidation.length(keyword, 128);
    }

    /**
     * 三个比例分别验证，禁止舍入后再检查或将缺失值补为零。
     */
    public static void configuration(SalespersonVO query) {
        if (!query.hasConfiguration()) {
            return;
        }
        TeamProfileValidation.rate(query.getCommissionRate());
        if (query.getAgentId() == null) {
            Assert.isTrue(query.getAgentCommissionShareRate() != null || query.getAgentProfitShareRate() != null,
                    "team.agent-rates-without-agent", "未关联代理时不能填写代理分配比例");
        } else {
            TeamProfileValidation.id(query.getAgentId());
            TeamProfileValidation.rate(query.getAgentCommissionShareRate());
            TeamProfileValidation.rate(query.getAgentProfitShareRate());
        }
    }

    private static void rate(BigDecimal rate) {
        Assert.isNull(rate, "team.rate-required", "提成和分配比例不能为空");
        BigDecimal maximum = new BigDecimal("100");
        boolean invalid = rate.signum() < 0 || rate.compareTo(maximum) > 0 || rate.stripTrailingZeros().scale() > 2;
        Assert.isTrue(invalid, "team.rate-invalid", "比例必须为0至100且最多两位小数");
    }

    /**
     * 空绑定对象表示解除，省略对象表示保留原绑定。
     */
    public static void account(TeamAccountBindingVO account) {
        if (account != null && account.getUserId() != null) {
            TeamProfileValidation.id(account.getUserId());
        }
    }
}
