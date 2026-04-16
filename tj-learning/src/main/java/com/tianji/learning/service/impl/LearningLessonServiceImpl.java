package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.client.course.CatalogueClient;
import com.tianji.api.client.course.CourseClient;
import com.tianji.api.client.learning.LearningClient;
import com.tianji.api.dto.course.CataSimpleInfoDTO;
import com.tianji.api.dto.course.CourseFullInfoDTO;
import com.tianji.api.dto.course.CourseSimpleInfoDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.domain.vo.LearningLessonVO;
import com.tianji.learning.enums.LessonStatus;
import com.tianji.learning.enums.PlanStatus;
import com.tianji.learning.mapper.LearningLessonMapper;
import com.tianji.learning.service.ILearningLessonService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LearningLessonServiceImpl extends ServiceImpl<LearningLessonMapper, LearningLesson> implements ILearningLessonService {
    private final CourseClient courseClient;
    private final CatalogueClient catalogueClient;
    private final LearningClient learningClient;

    @Transactional
    public void addLearningLesson(Long userId, List<Long> courseIds) {
        List<CourseSimpleInfoDTO> cInfos = courseClient.getSimpleInfoList(courseIds);
        if(cInfos.isEmpty()){
            //课程不存在，无法添加到课表
            return;
        }

        List<LearningLesson> lessonList=new ArrayList<>(cInfos.size());
        for (CourseSimpleInfoDTO cInfo : cInfos) {
            LearningLesson learningLesson = new LearningLesson();

            Integer validDuration = cInfo.getValidDuration();
            if(validDuration!=null&&validDuration>0){
                LocalDateTime now = LocalDateTime.now();
                learningLesson.setCreateTime(now);
                learningLesson.setExpireTime(now.plusMonths(validDuration));
            }

            learningLesson.setUserId(userId);
            learningLesson.setCourseId(cInfo.getId());

            lessonList.add(learningLesson);
        }
        //批量添加
        saveBatch(lessonList);
    }


    public PageDTO<LearningLessonVO> queryMyLesson(PageQuery query) {
        //1.获得当前登录用户id
        Long userId = UserContext.getUser();
        //2.到数据库中查询
        Page<LearningLesson> page = query()
                .eq("user_id", userId)
                .page(query.toMpPage("latest_learn_time", false));
        //3.转为vo
        List<LearningLesson> records = page.getRecords();
        if(records.isEmpty()){
            return PageDTO.empty(page);
        }
        List<Long> cIds = records.stream().map(r -> r.getCourseId()).collect(Collectors.toList());
        List<CourseSimpleInfoDTO> cInfos = courseClient.getSimpleInfoList(cIds);
        if(cInfos.isEmpty()){
            //课程不存在，无法添加到课表
            throw new BadRequestException("课程不存在");
        }
        //key是courseId,value是课程
        Map<Long, CourseSimpleInfoDTO> map = cInfos.stream()
                .collect(Collectors.toMap(CourseSimpleInfoDTO::getId, c -> c));

        //封装结果
        List<LearningLessonVO> vos=new ArrayList<>(records.size());
        for (LearningLesson record : records) {
            LearningLessonVO vo = BeanUtils.copyBean(record, LearningLessonVO.class);
            CourseSimpleInfoDTO course = map.get(vo.getCourseId());
            vo.setCourseName(course.getName());
            vo.setCourseCoverUrl(course.getCoverUrl());
            vo.setLearnedSections(course.getSectionNum());
            vos.add(vo);
        }
        return PageDTO.of(page,vos);
    }


    public LearningLessonVO queryLessonResently() {
        //1.获得登录用户id.
        Long userId = UserContext.getUser();
        //2.到learning_lesson中查询，复制到vo。userId,status=1,
        LearningLesson lesson = query().eq("user_id", userId)
                .eq("status", LessonStatus.LEARNING)
                .orderByDesc("latest_learn_time")
                .one();
        if (lesson == null) {
            return null;
        }
        LearningLessonVO vo = BeanUtils.copyBean(lesson, LearningLessonVO.class);

        //3.通过feign查询
        //3.1查询课程
        CourseFullInfoDTO course = courseClient.getCourseInfoById(lesson.getId(), false, false);
        if (course == null) {
            throw new BadRequestException("课程不存在");
        }
        vo.setCourseName(course.getName());
        vo.setSections(course.getSectionNum());
        vo.setCourseCoverUrl(course.getCoverUrl());
        //3.2查询课程数量 select count(*) from learning_lesson where user_id=#{userId}
        Integer courseMount = query().eq("user_id", userId)
                .count();
        vo.setCourseAmount(courseMount);
        //3.3查询小节信息
        List<CataSimpleInfoDTO> cataSimpleInfoDTOS =
                catalogueClient.batchQueryCatalogue(Collections.singleton(lesson.getLatestSectionId()));
        if(!cataSimpleInfoDTOS.isEmpty()){
            vo.setLatestSectionIndex(cataSimpleInfoDTOS.get(0).getCIndex());
            vo.setLatestSectionName(cataSimpleInfoDTOS.get(0).getName());
        }
        //4.返回
        return vo;
    }

    public void deleteCourse(Long courseId) {
        /*- 用户直接删除已失效的课程*/
        Long userId = UserContext.getUser();
        LearningLesson lesson = query().eq("user_id", userId)
                .eq("course_id", courseId)
                .one();
        if (lesson == null) {
            throw new BizIllegalException("课程不存在！");
        }
        //如果失效，删除
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireTime = lesson.getExpireTime();
        if(expireTime!=null&&now.isAfter(expireTime)){
            removeById(courseId);
            return;
        }
        throw new BizIllegalException("课程未过期！");
    }

    @Override
    public void refund(Long userId, Long courseId) {
        /*- 用户退款后触发课表自动删除*/

        if(courseId==null){
            throw new BizIllegalException("课程id不存在");
        }
        //用户退款后触发课表自动删除
        if(userId!=null){
            removeById(courseId);
            return;
        }

    }

    @Override
    public Long isLessonVaild(Long courseId) {
        Long userId = UserContext.getUser();
        //检查是否有该课程
        LearningLesson lesson = query().eq("user_id", userId)
                .eq("course_id", courseId)
                .one();
        if(lesson==null){
            throw new BizIllegalException("课程不存在！");
        }
        //过期
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireTime = lesson.getExpireTime();
        if(expireTime!=null&&now.isAfter(expireTime)){
            throw new BizIllegalException("课程已过期！");
        }
        return lesson.getCourseId();
    }

    @Override
    public LearningLessonVO queryLessonStatus(Long courseId) {
        Long userId = UserContext.getUser();
        LearningLessonVO vo;
        LearningLesson lesson = query().eq("user_id", userId)
                .eq("course_id", courseId)
                .one();
        //课程未购买
        if(lesson==null){
            return null;
        }else {
            vo = BeanUtils.copyBean(lesson, LearningLessonVO.class);
        }
        return vo;
    }

    @Override
    public Integer countNum(Long courseId) {
        Integer count = learningClient.countLearningLessonByCourse(courseId);
        return count;
    }
}
