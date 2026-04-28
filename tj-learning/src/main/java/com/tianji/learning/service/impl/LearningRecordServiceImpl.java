package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.client.course.CourseClient;
import com.tianji.api.client.learning.LearningClient;
import com.tianji.api.dto.course.CourseFullInfoDTO;
import com.tianji.api.dto.leanring.LearningLessonDTO;
import com.tianji.api.dto.leanring.LearningRecordDTO;
import com.tianji.api.dto.leanring.LearningRecordFormDTO;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.exceptions.DbException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.domain.po.LearningRecord;
import com.tianji.learning.enums.LessonStatus;
import com.tianji.learning.enums.SectionType;
import com.tianji.learning.mapper.LearningRecordMapper;
import com.tianji.learning.service.ILearningLessonService;
import com.tianji.learning.service.ILearningRecordService;
import com.tianji.learning.utils.LearningRecordDelayTaskHandle;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static com.tianji.common.constants.MqConstants.Exchange.LEARNING_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.LEARN_SECTION;

@Service
@RequiredArgsConstructor
public class LearningRecordServiceImpl extends ServiceImpl<LearningRecordMapper, LearningRecord> implements ILearningRecordService {
    private final ILearningLessonService learningLessonService;
    private final CourseClient courseClient;
    private final LearningRecordDelayTaskHandle taskHandle;
    private final RabbitMqHelper mqHelper;
    @Override
    public LearningLessonDTO queryLearningRecordByCourse(Long courseId) {
        //1.获得用户id
        Long userId = UserContext.getUser();
        //2.获得课表id
        LearningLesson lesson = learningLessonService.query().eq("user_id", userId)
                .eq("course_id", courseId)
                .one();
        if(lesson==null){
            return null;
        }
        //3.获得record
        List<LearningRecord> list = query()
                .eq("lesson_id", lesson.getId())
                .list();

        LearningLessonDTO dto = new LearningLessonDTO();
        dto.setId(lesson.getId());
        dto.setLatestSectionId(lesson.getLatestSectionId());
        List<LearningRecordDTO> records = BeanUtils.copyList(list, LearningRecordDTO.class);
        dto.setRecords(records);

        return dto;
    }

    @Override
    @Transactional
    public void commitRecord(LearningRecordFormDTO recordDTO) {
        //1.获得登录用户id
        Long userId = UserContext.getUser();
        //2.查询学习记录
        boolean finished=false;//当前小节是否完成
        SectionType sectionType= SectionType.of(recordDTO.getSectionType());
        if(sectionType==SectionType.EXAM){
            //2.1考试
            finished=handleExamRecord(recordDTO,userId);
        }else {
            //2.2视频
            finished=handleVideoRecord(recordDTO,userId);
        }
         if(!finished){
             //没有新学完的小节，无需更新课表中的学习进度
             return;
         }
        //3.更新课表信息
        handleLessonChange(recordDTO);
    }

    private void handleLessonChange(LearningRecordFormDTO recordDTO) {
        //1.查询课表
        LearningLesson lesson = learningLessonService.getById(recordDTO.getLessonId());
        if(lesson==null){
            throw new BizIllegalException("课程不存在！");
        }
        //2.判断是否有新完成的小节
        boolean allLearned=false;
        //3.如果有新完成的小节，则需查询课程数据
        CourseFullInfoDTO course = courseClient.getCourseInfoById(lesson.getCourseId(), false, false);
        if(course==null){
            throw new BizIllegalException("课程不存在！");
        }
        //4.比较课程是否全部学完
        allLearned = lesson.getLearnedSections() + 1 >= course.getSectionNum();
        //5.更新课表
        boolean success = learningLessonService.update()
                .set(allLearned, "status", LessonStatus.FINISHED)
                .set(lesson.getLearnedSections() == 0, "status", LessonStatus.LEARNING)

                .setSql("learned_sections=learned_sections+1")
                .eq("id",lesson.getId())
                .update();
    }

    private boolean handleVideoRecord(LearningRecordFormDTO recordDTO, Long userId) {
        //1.查询学习记录
        LearningRecord learningRecord=queryLearningRecord(recordDTO.getLessonId(),recordDTO.getSectionId());
        if(learningRecord==null){
            //3.不存在，添加
            //3.1.拷贝
            learningRecord = BeanUtils.copyBean(recordDTO, LearningRecord.class);
            //3.2.填充
            learningRecord.setUserId(userId);
            //3.3.添加数据库
            boolean success = save(learningRecord);
            if(!success){
                throw new DbException("添加失败！");
            }
            return false;
        }
        //2.存在，更新
        int moment = recordDTO.getMoment() == null ? 0:recordDTO.getMoment();
        boolean finished=!learningRecord.getFinished()&&moment*2>=recordDTO.getDuration();
        if(!finished){
            LearningRecord record=new LearningRecord();
            record.setId(learningRecord.getId());
            record.setLessonId(recordDTO.getLessonId());
            record.setSectionId(recordDTO.getSectionId());
            record.setMoment(recordDTO.getMoment());
            record.setFinished(learningRecord.getFinished());
            record.setUpdateTime(LocalDateTime.now());
            taskHandle.addLearningRecordTask(record);
            return false;
        }
        //第一次学完，更新数据
        boolean success = update()
                .set("moment", recordDTO.getMoment())
                .set("finished", true)
                .set("finish_time", recordDTO.getCommitTime())
                .eq("id", learningRecord.getId())
                .update();
        //清理缓存
        taskHandle.cleanRecordCache(recordDTO.getLessonId(),recordDTO.getSectionId());
        if(!success){
            throw new DbException("添加失败！");
        }
        /*下发学习完一个视频的消息，用来统计积分*/
        mqHelper.send(LEARNING_EXCHANGE,
                LEARN_SECTION,
                userId);
        return true;
    }

    private LearningRecord queryLearningRecord(Long lessonId, Long sectionId) {
        try {
            //1.查询redis
            LearningRecord record = taskHandle.readRecordCache(lessonId, sectionId);
            if(record!=null){
                return record;
            }
            //2.未命中
            //2.1.查数据库
            record = query()
                    .eq("lesson_id", lessonId)
                    .eq("section_id", sectionId)
                    .one();
            //2.2.存redis
            taskHandle.writeRecordCache(record);
            return record;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean handleExamRecord(LearningRecordFormDTO recordDTO, Long userId) {
        //1.拷贝
        LearningRecord learningRecord = BeanUtils.copyBean(recordDTO, LearningRecord.class);
        //2.填充
        learningRecord.setUserId(userId);
        learningRecord.setFinished(true);
        learningRecord.setFinishTime(recordDTO.getCommitTime());
        //3.添加数据库
        boolean success = save(learningRecord);
        if(!success){
            throw new DbException("添加失败！");
        }
        mqHelper.send(LEARNING_EXCHANGE,
                LEARN_SECTION,
                userId);
        return true;
    }
}
