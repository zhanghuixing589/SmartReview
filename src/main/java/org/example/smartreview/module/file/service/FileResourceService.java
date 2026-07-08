package org.example.smartreview.module.file.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.file.mapper.FileResourceMapper;
import org.springframework.stereotype.Service;

/**
 * 中文注释：FileResourceService 是 file_resource 表的统一持久化入口。
 * 当前文件业务逻辑主要在知识库上传/预览链路中编排，所以这里继承 ServiceImpl 提供基础 CRUD，避免重复写 mapper 调用。
 */
@Service
public class FileResourceService extends ServiceImpl<FileResourceMapper, FileResource> {
}
