package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.AnnouncementMapper;
import org.example.xueyu.model.dto.response.announcement.AnnouncementDetailResponse;
import org.example.xueyu.model.entity.Announcement;
import org.example.xueyu.service.AnnouncementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {
    
    @Autowired
    private AnnouncementMapper announcementMapper;
    
    @Override
    public PageResult<Announcement> getAnnouncementList(Integer pageNum, Integer pageSize) {
        // 1. 构建查询条件，按发布时间降序排列
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Announcement::getPublishTime);
        
        // 2. 分页查询
        Page<Announcement> page = new Page<>(pageNum, pageSize);
        Page<Announcement> result = announcementMapper.selectPage(page, wrapper);
        
        // 3. 返回分页结果
        return new PageResult<>(result.getTotal(), (int) result.getPages(), (int) result.getCurrent(), (int) result.getSize(), result.getRecords());
    }

    @Override
    public AnnouncementDetailResponse getAnnouncementDetail(Integer announcementId) {
        // 1. 查询公告详情
        Announcement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "公告不存在");
        }
        
        // 2. 构建响应
        AnnouncementDetailResponse response = new AnnouncementDetailResponse();
        response.setData(announcement);
        
        return response;
    }
}
