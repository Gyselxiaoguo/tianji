package com.tianji.learning.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.learning.domain.dto.LearningPlanDTO;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.domain.vo.LearningLessonVO;
import com.tianji.learning.domain.vo.LearningPlanPageVO;

import java.util.List;

public interface ILearningLessonService extends IService<LearningLesson> {
    void addLearningLesson(Long userId, List<Long> courseIds);

    PageDTO<LearningLessonVO> queryMyLesson(PageQuery query);

    LearningLessonVO queryLessonResently();

    void deleteCourse(Long courseId);

    void refund(Long userId,Long courseIds);

    Long isLessonVaild(Long courseId);

    LearningLessonVO queryLessonStatus(Long courseId);

    Integer countNum(Long courseId);

    void createPlan(LearningPlanDTO planDTO);

    LearningPlanPageVO queryPlan(PageQuery query);
}
