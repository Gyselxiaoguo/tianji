package com.tianji.remark.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.domain.po.LikedRecord;

import java.util.List;
import java.util.Set;

public interface ILikedRecordService extends IService<LikedRecord> {
    void isLiked(LikeRecordFormDTO likedDto);

    Set<Long> queryLikeStatus(List<Long> bizIds);

    void readAndDelete(String bizType, int maxBizSize);
}
