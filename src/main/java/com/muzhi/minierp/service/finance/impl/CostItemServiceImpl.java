package com.muzhi.minierp.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.muzhi.minierp.entity.finance.CostItem;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.CostItemMapper;
import com.muzhi.minierp.service.finance.ICostItemService;
import com.muzhi.minierp.util.Assert;
import com.muzhi.minierp.util.BeanConvertUtils;
import com.muzhi.minierp.vo.finance.CostItemVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 人工成本项配置维护，系统采购成本项保留名称和来源且不能通过普通配置改写。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class CostItemServiceImpl extends ServiceImpl<CostItemMapper, CostItem> implements ICostItemService {

    @Override
    public IPage<CostItemVO> listByPage(CostItemVO query, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<CostItem> criteria = Wrappers.lambdaQuery();
        String name = StringUtils.trimToNull(query.getName());
        if (name != null) {
            criteria.apply("name ILIKE CONCAT('%', {0}, '%')", name);
        }
        criteria.eq(query.getStatus() != null, CostItem::getStatus, query.getStatus());
        criteria.eq(query.getSource() != null, CostItem::getSource, query.getSource());
        criteria.orderByDesc(CostItem::getGmtModified, CostItem::getId);
        Page<CostItem> page = new Page<>(pageNum, pageSize);
        Page<CostItem> result = super.baseMapper.selectPage(page, criteria);
        return result.convert(item -> BeanConvertUtils.convert(item, CostItemVO.class));
    }

    @Override
    public List<CostItemVO> options() {
        LambdaQueryWrapper<CostItem> query = Wrappers.lambdaQuery();
        query.eq(CostItem::getStatus, OrderEnum.ConfigStatus.ENABLED.getCode());
        query.eq(CostItem::getSource, OrderEnum.CostSource.MANUAL.getCode());
        query.orderByAsc(CostItem::getName, CostItem::getId);
        List<CostItem> items = super.baseMapper.selectList(query);
        return BeanConvertUtils.mapList(items, CostItemVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CostItemVO create(CostItemVO form) {
        String name = form.getName().strip();
        this.checkNameAvailable(name, null);
        CostItem item = new CostItem();
        item.setId(IdWorker.getId());
        item.setName(name);
        item.setDescription(form.getDescription());
        item.setSource(OrderEnum.CostSource.MANUAL.getCode());
        item.setStatus(OrderEnum.ConfigStatus.ENABLED.getCode());
        item.setVersion(0L);
        item.setIsDeleted(false);
        try {
            super.baseMapper.insert(item);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("finance.cost-item.name-duplicated", "启用范围内已存在同名成本项", e);
        }
        return BeanConvertUtils.convert(item, CostItemVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CostItemVO update(CostItemVO form) {
        CostItem item = this.requireManual(form.getId(), form.getVersion());
        String name = form.getName().strip();
        if (!Objects.equals(item.getName(), name)) {
            this.checkNameAvailable(name, item.getId());
        }
        item.setName(name);
        item.setDescription(form.getDescription());
        try {
            this.saveVersioned(item);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("finance.cost-item.name-duplicated", "启用范围内已存在同名成本项", e);
        }
        return BeanConvertUtils.convert(this.load(item.getId()), CostItemVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CostItemVO changeStatus(CostItemVO form) {
        CostItem item = this.requireManual(form.getId(), form.getVersion());
        boolean unchanged = Objects.equals(item.getStatus(), form.getStatus());
        Assert.isTrue(unchanged, "finance.cost-item.status-unchanged", "成本项已是目标状态，请重新读取后确认");
        item.setStatus(form.getStatus());
        this.saveVersioned(item);
        return BeanConvertUtils.convert(this.load(item.getId()), CostItemVO.class);
    }

    private CostItem requireManual(Long id, Long version) {
        CostItem item = this.load(id);
        boolean systemItem = OrderEnum.CostSource.PURCHASE.getCode().equals(item.getSource());
        Assert.isTrue(systemItem, "finance.cost-item.system-readonly", "系统采购成本项不能按普通配置修改");
        boolean conflict = !Objects.equals(item.getVersion(), version);
        Assert.isTrue(conflict, "finance.cost-item.version-conflict", "配置已更新，请重新读取后确认");
        return item;
    }

    private CostItem load(Long id) {
        CostItem item = super.baseMapper.selectById(id);
        Assert.isNull(item, "finance.cost-item.not-found", "成本项不存在或已删除");
        return item;
    }

    private void checkNameAvailable(String name, Long excludeId) {
        LambdaQueryWrapper<CostItem> query = Wrappers.lambdaQuery();
        query.eq(CostItem::getName, name);
        query.eq(CostItem::getStatus, OrderEnum.ConfigStatus.ENABLED.getCode());
        query.ne(excludeId != null, CostItem::getId, excludeId);
        boolean duplicated = super.baseMapper.exists(query);
        Assert.isTrue(duplicated, "finance.cost-item.name-duplicated", "启用范围内已存在同名成本项");
    }

    /**
     * 以期望版本作为更新条件，状态变更保留独立接口。
     */
    private void saveVersioned(CostItem item) {
        LambdaUpdateWrapper<CostItem> update = Wrappers.lambdaUpdate();
        update.eq(CostItem::getId, item.getId());
        update.eq(CostItem::getVersion, item.getVersion());
        update.set(CostItem::getName, item.getName());
        update.set(CostItem::getDescription, item.getDescription());
        update.set(CostItem::getStatus, item.getStatus());
        update.set(CostItem::getVersion, Math.incrementExact(item.getVersion()));
        CostItem audit = new CostItem();
        int updated = super.baseMapper.update(audit, update);
        Assert.isTrue(updated != 1, "finance.cost-item.version-conflict", "配置已更新，请重新读取后确认");
    }
}
