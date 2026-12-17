package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.SalesOrderPostingFailure;
import com.muzhi.minierp.entity.system.SysUser;
import com.muzhi.minierp.mapper.finance.SalesOrderPostingFailureMapper;
import com.muzhi.minierp.mapper.system.SysUserMapper;
import com.muzhi.minierp.service.finance.ISalesOrderPostingFailureService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.SalesOrderPostingFailureVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 手动或自动入账失败后独立事务追加失败历史，不产生资金流水，成功结果见原收入流水。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-17
 */
@Service
@RequiredArgsConstructor
public class SalesOrderPostingFailureServiceImpl extends ServiceImpl<SalesOrderPostingFailureMapper, SalesOrderPostingFailure> implements ISalesOrderPostingFailureService {

    private final SysUserMapper sysUserMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(Long completionId, Integer completionVersion, Long userId,
            String roleCode, String failureReason) {
        SalesOrderPostingFailure failure = new SalesOrderPostingFailure();
        failure.setId(IdWorker.getId());
        failure.setCompletionId(completionId);
        failure.setCompletionVersion(completionVersion);
        failure.setCreateUser(userId);
        failure.setCreateRoleCode(roleCode);
        failure.setFailureReason(SalesOrderPostingFailureServiceImpl.limitReason(failureReason));
        failure.setIsDeleted(false);
        int inserted = super.baseMapper.insert(failure);
        Assert.isTrue(inserted != 1, "order.posting.failure-save-failed", "保存入账失败记录失败");
    }

    @Override
    public IPage<SalesOrderPostingFailureVO> listByCompletion(Long completionId,
            Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<SalesOrderPostingFailure> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPostingFailure::getCompletionId, completionId);
        query.orderByDesc(SalesOrderPostingFailure::getGmtCreate, SalesOrderPostingFailure::getId);
        Page<SalesOrderPostingFailure> page = new Page<>(pageNum, pageSize);
        Page<SalesOrderPostingFailure> result = super.baseMapper.selectPage(page, query);
        List<SalesOrderPostingFailureVO> views = BeanConvertUtils.mapList(result.getRecords(),
                SalesOrderPostingFailureVO.class);
        Map<Long, String> names = new HashMap<>();
        List<Long> userIds = new ArrayList<>();
        for (SalesOrderPostingFailureVO view : views) {
            if (view.getCreateUser() != null) {
                userIds.add(view.getCreateUser());
            }
        }
        if (!userIds.isEmpty()) {
            for (SysUser user : sysUserMapper.selectByIds(userIds.stream().distinct().toList())) {
                String name = StringUtils.isNotBlank(user.getRealName())
                        ? user.getRealName() : user.getUsername();
                names.put(user.getId(), name);
            }
        }
        for (SalesOrderPostingFailureVO view : views) {
            view.setOperatorName(view.getCreateUser() == null
                    ? view.getCreateRoleCode() : names.get(view.getCreateUser()));
        }
        Page<SalesOrderPostingFailureVO> viewPage = new Page<>(pageNum, pageSize, result.getTotal());
        viewPage.setRecords(views);
        return viewPage;
    }

    @Override
    public boolean existsByCompletion(Long completionId) {
        LambdaQueryWrapper<SalesOrderPostingFailure> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPostingFailure::getCompletionId, completionId);
        return super.baseMapper.exists(query);
    }

    @Override
    public SalesOrderPostingFailureVO latestByCompletion(Long completionId) {
        LambdaQueryWrapper<SalesOrderPostingFailure> query = Wrappers.lambdaQuery();
        query.eq(SalesOrderPostingFailure::getCompletionId, completionId);
        query.orderByDesc(SalesOrderPostingFailure::getGmtCreate, SalesOrderPostingFailure::getId);
        query.last("LIMIT 1");
        SalesOrderPostingFailure failure = super.baseMapper.selectOne(query);
        if (failure == null) {
            return null;
        }
        SalesOrderPostingFailureVO view = BeanConvertUtils.convert(failure, SalesOrderPostingFailureVO.class);
        if (failure.getCreateUser() == null) {
            view.setOperatorName(failure.getCreateRoleCode());
        } else {
            SysUser user = sysUserMapper.selectById(failure.getCreateUser());
            view.setOperatorName(user == null ? null
                    : (StringUtils.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername()));
        }
        return view;
    }

    private static String limitReason(String reason) {
        String value = StringUtils.trimToNull(reason);
        if (value == null) {
            return "入账失败，请核对后重试";
        }
        if (value.codePointCount(0, value.length()) <= 1024) {
            return value;
        }
        int end = value.offsetByCodePoints(0, 1024);
        return value.substring(0, end);
    }
}
