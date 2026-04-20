package com.tianji.learning.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.enums.LessonStatus;
import com.tianji.learning.mapper.LearningLessonMapper;
import com.tianji.learning.service.ILearningLessonService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

//@Component
@RequiredArgsConstructor
public class LessonStatusCheckJob {
    private final LearningLessonMapper lessonMapper;
    private final ILearningLessonService lessonService;

    @Scheduled(cron="0/5 * * * * ?")//每隔5秒检查一次课程是否失效
    public void checkInvalidLesson(){
        //1.查询有效课程
        List<LearningLesson> lessons = lessonMapper.selectList(new QueryWrapper<LearningLesson>()
                .in("status", LessonStatus.NOT_BEGIN,LessonStatus.LEARNING,LessonStatus.FINISHED));
        //2.判断是否过期
        for (LearningLesson lesson : lessons) {
            LocalDateTime now = LocalDateTime.now();
            //3.过期课程改为已失效
            if(now.isAfter(lesson.getExpireTime())){
                lesson.setStatus(LessonStatus.EXPIRED);
            }
        }
        //4.批量更新
        lessonService.updateBatchById(lessons);
    }
}
