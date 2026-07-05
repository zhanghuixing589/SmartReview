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

@Service
@RequiredArgsConstructor
public class SysDictService extends ServiceImpl<SysDictTypeMapper, SysDictType> {

    private final SysDictItemMapper dictItemMapper;

    public PageResult<SysDictType> pageTypes(String keyword, long pageNo, long pageSize) {
        return pageTypes(keyword, null, null, pageNo, pageSize);
    }

    public PageResult<SysDictType> pageTypes(String keyword, String dictCode, String dictName, long pageNo, long pageSize) {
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
        SysDictType type = toType(request);
        save(type);
        return type;
    }

    public SysDictType createChildType(Long parentId, DictTypeRequest request) {
        getRequiredType(parentId);
        SysDictType type = toType(request);
        type.setParentId(parentId);
        save(type);
        return type;
    }

    public SysDictType updateType(Long id, DictTypeRequest request) {
        SysDictType type = getRequiredType(id);
        BeanUtils.copyProperties(request, type);
        type.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        updateById(type);
        return type;
    }

    public boolean removeType(Long id) {
        getRequiredType(id);
        dictItemMapper.delete(new LambdaQueryWrapper<SysDictItem>().eq(SysDictItem::getDictTypeId, id));
        return removeById(id);
    }

    public List<SysDictItem> listItems(Long dictTypeId) {
        return dictItemMapper.selectList(new LambdaQueryWrapper<SysDictItem>()
                .eq(dictTypeId != null, SysDictItem::getDictTypeId, dictTypeId)
                .orderByAsc(SysDictItem::getSortNo)
                .orderByAsc(SysDictItem::getId));
    }

    public List<SysDictItem> listItemsByTypeCode(String dictCode) {
        SysDictType type = getOne(new LambdaQueryWrapper<SysDictType>()
                .eq(SysDictType::getDictCode, dictCode), false);
        if (type == null) {
            return List.of();
        }
        return listItems(type.getId()).stream()
                .filter(item -> item.getStatus() == null || item.getStatus() == 1)
                .toList();
    }

    public SysDictItem createItem(DictItemRequest request) {
        SysDictItem item = toItem(request);
        dictItemMapper.insert(item);
        return item;
    }

    public SysDictItem updateItem(Long id, DictItemRequest request) {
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
        SysDictItem item = dictItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return dictItemMapper.deleteById(id) > 0;
    }

    private SysDictType getRequiredType(Long id) {
        SysDictType type = getById(id);
        if (type == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return type;
    }

    private SysDictType toType(DictTypeRequest request) {
        SysDictType type = new SysDictType();
        BeanUtils.copyProperties(request, type);
        type.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        return type;
    }

    private SysDictItem toItem(DictItemRequest request) {
        SysDictItem item = new SysDictItem();
        BeanUtils.copyProperties(request, item);
        item.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        return item;
    }
}
