package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.cache.CategoryCache;
import com.tianji.api.client.course.CatalogueClient;
import com.tianji.api.client.course.CourseClient;
import com.tianji.api.client.search.SearchClient;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.course.CataSimpleInfoDTO;
import com.tianji.api.dto.course.CatalogueDTO;
import com.tianji.api.dto.course.CourseFullInfoDTO;
import com.tianji.api.dto.course.CourseSimpleInfoDTO;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.*;
import com.tianji.learning.domain.dto.QuestionFormDTO;
import com.tianji.learning.domain.po.InteractionQuestion;
import com.tianji.learning.domain.po.InteractionReply;
import com.tianji.learning.domain.query.QuestionAdminPageQuery;
import com.tianji.learning.domain.query.QuestionPageQuery;
import com.tianji.learning.domain.vo.QuestionAdminVO;
import com.tianji.learning.domain.vo.QuestionVO;
import com.tianji.learning.enums.QuestionStatus;
import com.tianji.learning.mapper.InteractionQuestionMapper;
import com.tianji.learning.service.IInteractionQuestionService;
import com.tianji.learning.service.IInteractionReplyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.bytebuddy.asm.Advice;
import org.apache.catalina.mbeans.UserMBean;
import org.checkerframework.checker.units.qual.A;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InteractionQuestionServiceImpl extends ServiceImpl<InteractionQuestionMapper, InteractionQuestion> implements IInteractionQuestionService {
    private final UserClient userClient;
    private final IInteractionReplyService replyService;
    private final SearchClient searchClient;
    private final CourseClient courseClient;
    private final CategoryCache categoryCache;
    private final CatalogueClient catalogueClient;

    @Override
    public void addQuestion(QuestionFormDTO formDTO) {
        Long userId = UserContext.getUser();
        InteractionQuestion question = BeanUtils.copyBean(formDTO, InteractionQuestion.class);
        question.setUserId(userId);
        question.setCreateTime(LocalDateTime.now());
        question.setUpdateTime(LocalDateTime.now());
        save(question);
    }

    @Override
    public PageDTO<QuestionVO> pageQuery(QuestionPageQuery query) {
        //1.courseId、sectionId不能都为null
        Long courseId = query.getCourseId();
        Long sectionId = query.getSectionId();
        if(courseId==null&&sectionId==null){
            throw new BizIllegalException("courseId、sectionId不能都为null");
        }
        //2.分页查询
        Page<InteractionQuestion> page = query()
                // 字段投影：排除 description 字段
                .select(InteractionQuestion.class, info -> !info.getProperty().equals("description"))
                // 条件
                .eq(query.getOnlyMine(), "user_id", UserContext.getUser())
                .eq(courseId != null, "course_id", courseId)
                .eq(sectionId != null, "section_id", sectionId)
                .eq("hidden", false)
                // 分页
                .page(query.toMpPage("create_time", false));
        List<InteractionQuestion> records = page.getRecords();
        if(records.isEmpty()){
            return PageDTO.empty(page);
        }
        //3.根据id查询提问者和最近一次回答的信息
        Set<Long> userIds=new HashSet<>();
        Set<Long> answerIds=new HashSet<>();
        //3.1.得到问题中的提问者的id和最近一次回答的id
        for (InteractionQuestion record : records) {
            if(!record.getAnonymity()){
                userIds.add(record.getUserId());
            }
            answerIds.add(record.getLatestAnswerId());
        }
        //3.2.根据id查询最近一次回答
        answerIds.remove(null);
        Map<Long,InteractionReply> replyMap=new HashMap<>();
        if(!answerIds.isEmpty()){
            List<InteractionReply> replies = replyService.listByIds(answerIds);
            for (InteractionReply reply : replies) {
                replyMap.put(reply.getId(),reply);
                if(!reply.getAnonymity()){
                    userIds.add(reply.getUserId());
                }
            }
        }
        //3.3.根据id查询用户信息
        userIds.remove(null);
        Map<Long, UserDTO> userMap=new HashMap<>();
        if(!userIds.isEmpty()){
            List<UserDTO> userDTOS = userClient.queryUserByIds(userIds);
            userMap = userDTOS.stream().collect(Collectors.toMap(UserDTO::getId, u -> u));
        }
        // 4.封装VO
        List<QuestionVO> list=new ArrayList<>();
        for (InteractionQuestion record : records) {
            QuestionVO questionVO = BeanUtils.copyBean(record, QuestionVO.class);
            if(!record.getAnonymity()){
                UserDTO user = userMap.get(record.getUserId());
                if(user!=null){
                    questionVO.setUserName(user.getName());
                    questionVO.setUserIcon(user.getIcon());
                }
            }

            InteractionReply answer = replyMap.get(record.getLatestAnswerId());
            if(answer!=null){
                questionVO.setLatestReplyContent(answer.getContent());
                if(!answer.getAnonymity()){
                    UserDTO userDTO = userMap.get(answer.getUserId());
                    questionVO.setLatestReplyUser(userDTO.getName());
                }
            }
            list.add(questionVO);
        }

        return PageDTO.of(page,list);
    }

    @Override
    public QuestionVO queryById(Long id) {
        //1.查询数据库
        InteractionQuestion question = getById(id);
        if(question==null||question.getHidden()){
            return null;
        }
        QuestionVO questionVO = BeanUtils.copyBean(question, QuestionVO.class);
        if(!question.getAnonymity()){
            //2.根据userId查询用户信息
            Long userId = question.getUserId();
            UserDTO user = userClient.queryUserById(userId);
            //3.封装返回
            questionVO.setUserName(user.getName());
            questionVO.setUserIcon(user.getIcon());
        }
        return questionVO;
    }

    @Override
    public PageDTO<QuestionAdminVO> adminPageQuery(QuestionAdminPageQuery query) {
        //1.根据courseName获得courseId
        List<Long> courseIds=null;
        if(query.getCourseName()!=null){
            courseIds = searchClient.queryCoursesIdByName(query.getCourseName());
            if(courseIds.isEmpty()){
                return PageDTO.empty(0L,0L);
            }
        }

        //2.根据courseId查数据库
        Integer status = query.getStatus();
        LocalDateTime beginTime = query.getBeginTime();
        LocalDateTime endTime = query.getEndTime();
        Page<InteractionQuestion> page = query()
                .in(courseIds!=null,"course_id", courseIds)
                .eq(status != null, "status", status)
                .gt(beginTime != null, "begin_time", beginTime)
                .lt(endTime != null, "end_time", endTime)
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<InteractionQuestion> questions = page.getRecords();
        if(questions.isEmpty()){
            return PageDTO.empty(page);
        }
        //3.获得 用户数据，课程数据，分类数据,得到chapterName,sectionName,categoryName,userName
        Set<Long> userIds=new HashSet<>();
        Set<Long> cIds=new HashSet<>();
        Set<Long> cataIds=new HashSet<>();
        for (InteractionQuestion question : questions) {
            userIds.add(question.getUserId());
            cIds.add(question.getCourseId());
            cataIds.add(question.getChapterId());
            cataIds.add(question.getSectionId());
        }
        userIds.remove(null);
        List<UserDTO> userDTOS = userClient.queryUserByIds(userIds);
        Map<Long, UserDTO> userMap=new HashMap<>();
        if(!userDTOS.isEmpty()){
            userMap = userDTOS.stream().collect(Collectors.toMap(UserDTO::getId, u -> u));
        }

        cIds.remove(null);
        List<CourseSimpleInfoDTO> cInfoList = courseClient.getSimpleInfoList(cIds);
        Map<Long, CourseSimpleInfoDTO> courseMap=new HashMap<>();
        if(!cInfoList.isEmpty()){
            courseMap = cInfoList.stream().collect(Collectors.toMap(CourseSimpleInfoDTO::getId, c -> c));
        }

        cataIds.remove(null);
        List<CataSimpleInfoDTO> cateSimpleInfoDTOS = catalogueClient.batchQueryCatalogue(cataIds);
        Map<Long, String> cateMap=new HashMap<>();
        if(!cateSimpleInfoDTOS.isEmpty()){
            cateMap = cateSimpleInfoDTOS.stream().collect(Collectors.toMap(CataSimpleInfoDTO::getId, CataSimpleInfoDTO::getName));
        }

        //4.封装
        List<QuestionAdminVO> vos=new ArrayList<>();
        for (InteractionQuestion question : questions) {
            //4.1.属性拷贝
            QuestionAdminVO vo = BeanUtils.copyBean(question, QuestionAdminVO.class);
            //4.2.userName
            UserDTO userDTO = userMap.get(question.getUserId());
            if(userDTO!=null){
                vo.setUserName(userDTO.getName());
            }
            //4.3.courseName,categoryName
            CourseSimpleInfoDTO course = courseMap.get(question.getCourseId());
            if(course!=null){
                vo.setCourseName(course.getName());
                vo.setCategoryName(categoryCache.getCategoryNames(course.getCategoryIds()));
            }
            //4.4.chapterName,sectionName
            String chapterName = cateMap.getOrDefault(question.getChapterId(),"");
            String sectionName = cateMap.getOrDefault(question.getSectionId(), "");
            vo.setChapterName(chapterName);
            vo.setSectionName(sectionName);
            vos.add(vo);
        }
        return PageDTO.of(page,vos);
    }

    @Override
    public void alterQuestion(Long id, QuestionFormDTO formDTO) {
        boolean success = update()
                .eq("id", id)
                .set(!StringUtils.isBlank(formDTO.getTitle()), "title", formDTO.getTitle())
                .set(!StringUtils.isBlank(formDTO.getDescription()), "description", formDTO.getDescription())
                .set(formDTO.getAnonymity()!=null,"anonymity", formDTO.getAnonymity())
                .update();
        if(success){
            log.info("更新成功！");
        }
    }

    @Override
    @Transactional
    public void deleteQuestion(Long id) {
        //1.查询问题是否存在
        InteractionQuestion question = getById(id);
        if(question==null){
            throw new BadRequestException("该问题不存在");
        }
        //2.判断是否是当前用户提问的
        if(!Objects.equals(UserContext.getUser(), question.getUserId())){
            //3.如果不是,不能删除，则报错
            throw new BadRequestException("只能删除自己发出的问题");
        }
        //4.如果是则删除问题
        removeById(id);
        //5.然后删除问题下的回答及评论
        replyService.remove(new QueryWrapper<InteractionReply>().eq("question_id",id));
    }

    @Override
    public void adminShowOrHidden(Long id, Boolean hidden) {
        boolean success = update()
                .eq("id", id)
                .set("hidden", hidden)
                .update();
        if(success){
            log.info(hidden?"隐藏成功":"显示成功");
        }
    }

    @Override
    @Transactional
    public QuestionAdminVO adminQueryById(Long id) {
        //1.根据id查询表
        InteractionQuestion question = getById(id);
        if(question==null){
            throw new BadRequestException("问题不存在");
        }
        QuestionAdminVO vo = BeanUtils.copyBean(question, QuestionAdminVO.class);
        //2.根据userId查询提问者信息
        UserDTO user = userClient.queryUserById(question.getUserId());
        if(user!=null){
            //管理端，无论是否隐藏，都显示
            vo.setUserName(user.getName());
            vo.setUserIcon(user.getIcon());
        }
        //3.根据courseId获得课程信息、目录信息、教师信息
        CourseFullInfoDTO course = courseClient.getCourseInfoById(question.getCourseId(),
                true, true);
        if(course!=null){
            vo.setCourseName(course.getName());
            //课程三级分类
            vo.setCategoryName(categoryCache.getCategoryNames(course.getCategoryIds()));
            //获取教师名称
            List<Long> teacherIds = course.getTeacherIds();
            if(CollUtils.isEmpty(teacherIds)){
                throw new BizIllegalException("教师不存在！");
            }
            List<UserDTO> teachers = userClient.queryUserByIds(teacherIds);
            if(CollUtils.isNotEmpty(teachers)){
                String teacherName = teachers.stream().map(UserDTO::getName).collect(Collectors.joining("、"));
                vo.setTeacherName(teacherName);
            }
        }
        //课程所属章节
        Set<Long> chapterAndSectionIds=new HashSet<>();
        chapterAndSectionIds.add(question.getChapterId());
        chapterAndSectionIds.add(question.getSectionId());
        List<CataSimpleInfoDTO> cataDTOs = catalogueClient.batchQueryCatalogue(chapterAndSectionIds);
        if(CollUtils.isEmpty(cataDTOs)){
            throw new BizIllegalException("章和节不存在！");
        }
        Map<Long, String> cataMap = cataDTOs.stream().
                collect(Collectors.toMap(CataSimpleInfoDTO::getId, CataSimpleInfoDTO::getName));
        vo.setChapterName(cataMap.getOrDefault(question.getChapterId(),""));
        vo.setSectionName(cataMap.getOrDefault(question.getSectionId(),""));
        //4.改变状态为已查看
        update().eq("id",id)
                .set("status", QuestionStatus.CHECKED)
                .update();

        return vo;
    }
}
