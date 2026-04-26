package com.tianji.remark.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.domain.dto.LikedTimesDTO;
import com.tianji.remark.domain.po.LikedRecord;
import com.tianji.remark.mapper.LikedRecordMapper;
import com.tianji.remark.service.ILikedRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.StringRedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.tianji.common.constants.MqConstants.Exchange.LIKE_RECORD_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.LIKED_TIMES_KEY_TEMPLATE;
import static com.tianji.remark.constants.RedisConstants.LIKES_BIZ_KEY_PREFIX;
import static com.tianji.remark.constants.RedisConstants.LIKES_TIMES_KEY_PREFIX;

@Service
@RequiredArgsConstructor
public class LikedRecordServiceRedisImpl extends ServiceImpl<LikedRecordMapper, LikedRecord> implements ILikedRecordService {
    private final RabbitMqHelper mqHelper;
    private final StringRedisTemplate redisTemplate;
    @Override
    public void isLiked(LikeRecordFormDTO likedDto) {
        //1.判断点赞/取消
        boolean success=likedDto.getLiked()?like(likedDto):unLike(likedDto);
        if(!success){
            return;
        }
        //2.统计当前业务点赞数
        Long likedTimes = redisTemplate.opsForSet().size(LIKES_BIZ_KEY_PREFIX + likedDto.getBizId());
        if(likedTimes==null){
            return;
        }
        //3.缓存点赞数量
        redisTemplate.opsForZSet().add(LIKES_TIMES_KEY_PREFIX+likedDto.getBizType(),
                likedDto.getBizId().toString(),
                likedTimes);

    }

    @Override
    public Set<Long> queryLikeStatus(List<Long> bizIds) {
        //1.获得用户id
        Long userId = UserContext.getUser();

        //2.批量查询
        List<Object> objects = redisTemplate.executePipelined(new RedisCallback<Object>() {
            @Override
            public Object doInRedis(RedisConnection connection) throws DataAccessException {
                StringRedisConnection src = (StringRedisConnection) connection;
                for (Long bizId : bizIds) {
                    src.sIsMember(LIKES_BIZ_KEY_PREFIX + bizId, userId.toString());
                }
                return null;
            }
        });
        Set<Long> set=new HashSet<>();
        /*for (int i = 0; i < objects.size(); i++) {
            boolean o = (boolean) objects.get(i);
            if(o){
                set.add(bizIds.get(i));
            }
        }*/
        set = IntStream.range(0, objects.size())
                .filter(o -> (boolean) objects.get(o))
                .mapToObj(b -> bizIds.get(b))
                .collect(Collectors.toSet());
        return set;
    }

    @Override
    public void readAndDelete(String bizType, int maxBizSize) {
        //1.从缓存中读取并删除数据
        String key=LIKES_TIMES_KEY_PREFIX+bizType;
        Set<ZSetOperations.TypedTuple<String>> typedTuples =
                redisTemplate.opsForZSet().popMin(key, maxBizSize);
        if(CollUtils.isEmpty(typedTuples))
        {
            return;
        }
        //数据转换
        List<LikedTimesDTO> list=new ArrayList<>();
        for (ZSetOperations.TypedTuple<String> tuple : typedTuples) {
            String value = tuple.getValue();
            Double score = tuple.getScore();
            if(value==null||score==null){
                continue;
            }
            Long bizId= Long.valueOf(value);
            Integer likedTimes=score.intValue();
            list.add(LikedTimesDTO.of(bizId,likedTimes));
        }
        //发送到消息队列
        mqHelper.send(LIKE_RECORD_EXCHANGE,
                StringUtils.format(LIKED_TIMES_KEY_TEMPLATE, bizType),
                list);
    }

    private boolean unLike(LikeRecordFormDTO likedDto) {
        //1.获得点赞用户id
        Long userId = UserContext.getUser();
        //2.删除点赞记录
        Long count = redisTemplate.opsForSet().remove(LIKES_BIZ_KEY_PREFIX + likedDto.getBizId(),
                userId.toString());
        //3.判断是否成功
        return count!=null&&count>0;
    }

    private boolean like(LikeRecordFormDTO likedDto) {
        //1.获得点赞用户id
        Long userId = UserContext.getUser();
        //2.新增点赞记录
        Long count = redisTemplate.opsForSet().add(LIKES_BIZ_KEY_PREFIX + likedDto.getBizId(),
                userId.toString());
        //3.判断是否成功
        return count!=null&&count>0;
    }

}
