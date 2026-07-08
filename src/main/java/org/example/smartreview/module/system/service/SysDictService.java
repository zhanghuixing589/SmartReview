package org.example.smartreview.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.system.dto.DictItemRequest;
import org.example.smartreview.module.system.dto.DictTypeRequest;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.entity.SysDictItem;
import org.example.smartreview.module.system.entity.SysDictType;
import org.example.smartreview.module.system.mapper.SysDictItemMapper;
import org.example.smartreview.module.system.mapper.SysDictTypeMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 中文注释：SysDictService 属于系统管理与权限模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。
 */
@Service
@RequiredArgsConstructor
public class SysDictService extends ServiceImpl<SysDictTypeMapper, SysDictType> {

    private final SysDictItemMapper dictItemMapper;

    public PageResult<SysDictType> pageTypes(String keyword, long pageNo, long pageSize) {
        // 中文注释：旧接口只传 keyword，这里委托到新查询方法以保持兼容。
        return pageTypes(keyword, null, null, pageNo, pageSize);
    }

    public PageResult<SysDictType> pageTypes(String keyword, String dictCode, String dictName, long pageNo, long pageSize) {
        // 中文注释：dictCode/dictName 是精确筛选入口，keyword 是兼容旧页面的综合模糊搜索。
        var query = new LambdaQueryWrapper<SysDictType>()
                .like(StringUtils.hasText(dictCode), SysDictType::getDictCode, dictCode)
                .like(StringUtils.hasText(dictName), SysDictType::getDictName, dictName)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(SysDictType::getDictCode, keyword)
                        .or()
                        .like(SysDictType::getDictName, keyword))
                .orderByDesc(SysDictType::getCreatedAt);
        Page<SysDictType> page = page(new Page<>(pageNo, pageSize), query);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public SysDictType createType(DictTypeRequest request) {
        // 中文注释：创建字典类型统一走 toType，是为了集中处理默认启用状态。
        SysDictType type = toType(request);
        save(type);
        return type;
    }

    public SysDictType createChildType(Long parentId, DictTypeRequest request) {
        // 中文注释：创建子类型前先确认父类型存在，避免产生断开的字典层级。
        getRequiredType(parentId);
        SysDictType type = toType(request);
        type.setParentId(parentId);
        save(type);
        return type;
    }

    public SysDictType updateType(Long id, DictTypeRequest request) {
        // 中文注释：更新字典类型前先校验存在，避免更新 0 行但前端误判成功。
        SysDictType type = getRequiredType(id);
        BeanUtils.copyProperties(request, type);
        type.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        updateById(type);
        return type;
    }

    public boolean removeType(Long id) {
        // 中文注释：删除类型前先确认存在，保证不存在和已删除两种情况都返回明确错误。
        getRequiredType(id);
        // 中文注释：字典项依赖字典类型，删除类型时同步删除子项，避免留下无法被页面管理的孤儿项。
        dictItemMapper.delete(new LambdaQueryWrapper<SysDictItem>().eq(SysDictItem::getDictTypeId, id));
        return removeById(id);
    }

    public List<SysDictItem> listItems(Long dictTypeId) {
        // 中文注释：dictTypeId 可为空是为了兼容管理页全量查看，传入时则只看某一类字典项。
        return dictItemMapper.selectList(new LambdaQueryWrapper<SysDictItem>()
                .eq(dictTypeId != null, SysDictItem::getDictTypeId, dictTypeId)
                .orderByAsc(SysDictItem::getSortNo)
                .orderByAsc(SysDictItem::getId));
    }

    public List<SysDictItem> listItemsByTypeCode(String dictCode) {
        // 中文注释：业务页面更常按字典编码取选项，所以这里先把 dictCode 转成 dictTypeId。
        SysDictType type = getOne(new LambdaQueryWrapper<SysDictType>()
                .eq(SysDictType::getDictCode, dictCode), false);
        if (type == null) {
            // 中文注释：字典不存在时返回空集合，比抛错更适合模板/下拉框这类可选配置。
            return List.of();
        }
        return listItems(type.getId()).stream()
                // 中文注释：业务侧只使用启用项，停用项仍保留在管理端用于历史维护。
                .filter(item -> item.getStatus() == null || item.getStatus() == 1)
                .toList();
    }

    public SysDictItem createItem(DictItemRequest request) {
        // 中文注释：创建字典项统一走 toItem，保证排序号和状态都有默认值。
        SysDictItem item = toItem(request);
        dictItemMapper.insert(item);
        return item;
    }

    public SysDictItem updateItem(Long id, DictItemRequest request) {
        // 中文注释：字典项不继承 ServiceImpl，更新前需要直接通过 mapper 校验存在。
        SysDictItem item = dictItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        BeanUtils.copyProperties(request, item);
        item.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        dictItemMapper.updateById(item);
        return item;
    }

    public boolean removeItem(Long id) {
        // 中文注释：删除字典项前先校验存在，避免重复删除时前端误以为成功。
        SysDictItem item = dictItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return dictItemMapper.deleteById(id) > 0;
    }

    private SysDictType getRequiredType(Long id) {
        // 中文注释：字典类型存在性校验集中在这里，供更新、删除、创建子类型复用。
        SysDictType type = getById(id);
        if (type == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return type;
    }

    private SysDictType toType(DictTypeRequest request) {
        // 中文注释：DTO 转类型实体时统一默认启用，避免创建接口遗漏 status。
        SysDictType type = new SysDictType();
        BeanUtils.copyProperties(request, type);
        type.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        return type;
    }

    private SysDictItem toItem(DictItemRequest request) {
        // 中文注释：DTO 转字典项时统一处理 sortNo/status 默认值，保证列表排序和启用状态稳定。
        SysDictItem item = new SysDictItem();
        BeanUtils.copyProperties(request, item);
        item.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        return item;
    }
}
