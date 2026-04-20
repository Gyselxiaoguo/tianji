package com.tianji.learning.utils;

import com.tianji.common.utils.JsonUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.domain.po.LearningRecord;
import com.tianji.learning.mapper.LearningRecordMapper;
import com.tianji.learning.service.ILearningLessonService;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;


import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


@Component
@RequiredArgsConstructor
public class LearningRecordDelayTaskHandle {

    private final StringRedisTemplate stringRedisTemplate;
    private final DelayQueue<DelayTask<DelayData>> queue = new DelayQueue<>();
    private final LearningRecordMapper recordMapper;
    private final ILearningLessonService lessonService;

    private static final String RECORD_KEY_TEMPLATE="learning:record:{}";
    private static volatile boolean begin=true;

    @PostConstruct
    public void init(){
        CompletableFuture.runAsync(()->handleDelayTask());
    }
    @PreDestroy
    public void destory(){
        begin=false;
    }

    public void handleDelayTask(){
        while (begin){
            try {
                DelayTask<DelayData> task = queue.take();
                DelayData data = task.getData();
                //1.查询redis缓存
                LearningRecord recordCache = readRecordCache(data.getLessonId(), data.getSectionId());
                if(recordCache==null){
                    continue;
                }
                //2.比较数据是否一致
                if(!data.getMoment().equals(recordCache.getMoment())){
                    //不一致
                    continue;
                }
                //3.跟新学习记录
                recordCache.setFinished(null);
                recordMapper.updateById(recordCache);
                //4.更新课表
                LearningLesson lesson = new LearningLesson();
                lesson.setLatestLearnTime(LocalDateTime.now());
                lesson.setLatestSectionId(recordCache.getSectionId());
                lesson.setId(recordCache.getLessonId());
                lessonService.updateById(lesson);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

    }
    public void addLearningRecordTask(LearningRecord record){
        //1.添加数据到缓存
        writeRecordCache(record);
        //2.提交延时任务
        queue.add(new DelayTask<>(new DelayData(record),Duration.ofSeconds(20)));
    }

    public void writeRecordCache(LearningRecord record) {
        try {
            //1.key
            String key= StringUtils.format(RECORD_KEY_TEMPLATE,record.getLessonId());
            //2.写入数据
            String json = JsonUtils.toJsonStr(new RedisData(record));
            stringRedisTemplate.opsForHash().put(key,record.getSectionId().toString(),json);
            //3.期限
            stringRedisTemplate.expire(key, Duration.ofMinutes(1));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    public LearningRecord readRecordCache(Long lessonId,Long sectionId){
        try {
            //1.key
            String key= StringUtils.format(RECORD_KEY_TEMPLATE,lessonId);
            //2.读缓存
            Object o = stringRedisTemplate.opsForHash().get(key, sectionId.toString());
            if(o==null){
                return null;
            }
            LearningRecord record = JsonUtils.toBean(o.toString(), LearningRecord.class);
            return record;
        } catch (Exception e) {
            return null;
        }
    }
    public void cleanRecordCache(Long lessonId,Long sectionId){
        //1.key
        String key= StringUtils.format(RECORD_KEY_TEMPLATE,lessonId);
        //2.清除缓存
        stringRedisTemplate.opsForHash().delete(key,sectionId.toString());
    }

    @Data
    @NoArgsConstructor
    private static class RedisData{
        private Long id;
        private Integer moment;
        private Boolean finished;

        public RedisData(LearningRecord record) {
            this.id = record.getId();
            this.moment = record.getMoment();
            this.finished = record.getFinished();
        }
    }

    @Data
    @NoArgsConstructor
    private static class DelayData{
        private Long lessonId;
        private Long sectionId;
        private Integer moment;

        public DelayData(LearningRecord record) {
            this.lessonId = record.getLessonId();
            this.sectionId = record.getSectionId();
            this.moment = record.getMoment();
        }
    }

}
