package com.tianji.remark.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.domain.dto.LikedTimesDTO;
import com.tianji.remark.domain.po.LikedRecord;
import com.tianji.remark.mapper.LikedRecordMapper;
import com.tianji.remark.service.ILikedRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.tianji.common.constants.MqConstants.Exchange.LIKE_RECORD_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.LIKED_TIMES_KEY_TEMPLATE;

//@Service
@RequiredArgsConstructor
public class LikedRecordServiceImpl extends ServiceImpl<LikedRecordMapper, LikedRecord> implements ILikedRecordService {
    private final RabbitMqHelper mqHelper;
    @Override
    public void isLiked(LikeRecordFormDTO likedDto) {
        //1.判断点赞/取消
        boolean success=likedDto.getLiked()?like(likedDto):unLike(likedDto);
        if(!success){
            return;
        }
        //2.统计当前业务点赞数
        Integer likeTimes = query().eq("biz_id", likedDto.getBizId()).count();

        //3.通知给其他业务
        mqHelper.send(LIKE_RECORD_EXCHANGE,
                StringUtils.format(LIKED_TIMES_KEY_TEMPLATE, likedDto.getBizType()),
                LikedTimesDTO.of(likedDto.getBizId(), likeTimes));

    }

    @Override
    public Set<Long> queryLikeStatus(List<Long> bizIds) {
        //1.获得用户id
        Long userId = UserContext.getUser();
        //2.查询点赞业务
        List<LikedRecord> likedBizs = query()
                .in("biz_id", bizIds)
                .eq("user_id", userId)
                .list();
        return likedBizs.stream().map(LikedRecord::getBizId).collect(Collectors.toSet());
    }

    @Override
    public void readAndDelete(String bizType, int maxBizSize) {

    }

    private boolean unLike(LikeRecordFormDTO likedDto) {
        //直接删除，返回true说明数据存在
        Long userId = UserContext.getUser();

        boolean success = remove(new QueryWrapper<LikedRecord>()
                .eq("user_id", userId)
                .eq("biz_id", likedDto.getBizId()));
        return success;
    }

    private boolean like(LikeRecordFormDTO likedDto) {
        LikedRecord likedRecord = new LikedRecord();
        Long userId = UserContext.getUser();
        //1.查询数据库中是否存在
        Integer count = query().eq("user_id", userId)
                .eq("biz_id", likedDto.getBizId())
                .count();
        if(count>0){
            //1.1存在，结束
            return false;
        }
        //1.2.不存在，新增
        likedRecord.setUserId(userId);
        likedRecord.setBizId(likedDto.getBizId());
        likedRecord.setBizType(likedDto.getBizType());
        likedRecord.setCreateTime(LocalDateTime.now());
        likedRecord.setUpdateTime(LocalDateTime.now());
        save(likedRecord);
        return true;


    }

}
