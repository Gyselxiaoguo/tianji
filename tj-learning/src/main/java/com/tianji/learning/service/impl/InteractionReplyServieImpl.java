package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.constants.Constant;
import com.tianji.common.domain.R;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.SPELUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.dto.ReplyDTO;
import com.tianji.learning.domain.po.InteractionQuestion;
import com.tianji.learning.domain.po.InteractionReply;
import com.tianji.learning.domain.query.ReplyPageQuery;
import com.tianji.learning.domain.vo.ReplyVO;
import com.tianji.learning.enums.QuestionStatus;
import com.tianji.learning.mapper.InteractionQuestionMapper;
import com.tianji.learning.mapper.InteractionReplyMapper;
import com.tianji.learning.service.IInteractionQuestionService;
import com.tianji.learning.service.IInteractionReplyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.tianji.common.constants.MqConstants.Exchange.LEARNING_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.LEARN_SECTION;
import static com.tianji.common.constants.MqConstants.Key.WRITE_REPLY;

@Service
@RequiredArgsConstructor
@Slf4j
public class InteractionReplyServieImpl extends ServiceImpl<InteractionReplyMapper, InteractionReply> implements IInteractionReplyService {
    private final InteractionQuestionMapper questionMapper;
    private final UserClient userClient;
    private final RabbitMqHelper mqHelper;
    @Override
    @Transactional
    public void addReply(ReplyDTO replyDTO) {
        //1.将回答/评论写入数据库
        Long userId = UserContext.getUser();
        InteractionReply reply = BeanUtils.copyBean(replyDTO, InteractionReply.class);
        reply.setUserId(userId);
        reply.setCreateTime(LocalDateTime.now());
        reply.setUpdateTime(LocalDateTime.now());
        save(reply);
        //2.判断是否是回答
        if(Objects.equals(replyDTO.getAnswerId(), replyDTO.getQuestionId())){
            //2.1.是，修改最近一次回答的id，问题回答次数+1
            questionMapper.update(null,
                    new UpdateWrapper<InteractionQuestion>()
                            .eq("id", replyDTO.getQuestionId())
                            .set("latest_answer_id", UserContext.getUser())
                            .setSql("answer_times = answer_times + 1") // 原代码少了这行末尾的右括号
            );
            mqHelper.send(LEARNING_EXCHANGE,
                    WRITE_REPLY,
                    userId);
        }
        //2.2.否,相关评论次数+1
        update().eq("id",replyDTO.getTargetReplyId())
                .setSql("reply_times=reply_times+1")
                .update();
        //3.是否是学生提交
        if(replyDTO.getIsStudent()){
            //3.1是，标记问题状态为未查看
            questionMapper.update(null,
                    new UpdateWrapper<InteractionQuestion>()
                            .eq("id", replyDTO.getQuestionId())
                            .set("status", QuestionStatus.UN_CHECK)
            );
        }

    }

    @Override
    public PageDTO<ReplyVO> replyAdminPageQuery(ReplyPageQuery query) {
        //1、校验问题id是否存在
        if (query.getQuestionId() == null && query.getAnswerId() == null) {
            throw new BadRequestException("问题id和回答id不能为空！");
        }
        //1.分页查询
        Page<InteractionReply> page = query()
                .eq(query.getQuestionId() != null,"question_id", query.getQuestionId())
                .eq("answer_id", query.getAnswerId() == null ? 0L : query.getAnswerId())//非0，就是评论
                .page(query.toMpPage( //先根据点赞数降排，点赞数相同，再按照创建时间升排
                        new OrderItem(Constant.DATA_FIELD_NAME_LIKED_TIME, false),
                        new OrderItem(Constant.DATA_FIELD_NAME_CREATE_TIME, true)));
        List<InteractionReply> records = page.getRecords();
        if(CollUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        Map<Long, UserDTO> userMap = getLongUserDTOMap(records);

        //5.封装
        List<ReplyVO> vos=new ArrayList<>();
        for (InteractionReply record : records) {
            ReplyVO vo = BeanUtils.copyBean(record, ReplyVO.class);
            vo.setCreateTime(LocalDateTime.now());
            UserDTO userDTO = userMap.get(record.getUserId());
            if(userDTO!=null){
                vo.setUserIcon(userDTO.getIcon());
                vo.setUserName(userDTO.getName());
                vo.setUserType(userDTO.getType());
            }
            UserDTO targetUserDTO = userMap.get(record.getTargetUserId());
            if(targetUserDTO!=null){
                vo.setTargetUserName(targetUserDTO.getName());
            }
            /*Integer count = query().eq("target_reply_id", record.getId()).count();
            vo.setReplyTimes(count);*/
            vos.add(vo);

        }
        return PageDTO.of(page,vos);
    }

    private Map<Long, UserDTO> getLongUserDTOMap(List<InteractionReply> records) {
        //2.数据处理，需要查询：提问者信息、回复目标信息 （不管用户是否匿名，均要查询）
        Set<Long> userIds=new HashSet<>();
        Set<Long> targetReplyIds=new HashSet<>();
        for (InteractionReply record : records) {
            userIds.add(record.getUserId());
            userIds.add(record.getTargetUserId());
            if (record.getTargetReplyId() != null && record.getTargetReplyId() > 0) {
                targetReplyIds.add(record.getTargetReplyId());
            }
        }
        //3.查询目标回复的用户信息
        if(!targetReplyIds.isEmpty()){
            List<InteractionReply> targetReplies = listByIds(targetReplyIds);
            Set<Long> targetUserIdSet = targetReplies.stream()
                    .map(InteractionReply::getUserId).collect(Collectors.toSet());
            userIds.addAll(targetUserIdSet);
        }
        //4.查询用户信息
        List<UserDTO> userDTOS = userClient.queryUserByIds(userIds);
        Map<Long,UserDTO> userMap=new HashMap<>(userDTOS.size());
        if(!userDTOS.isEmpty()){
            userMap = userDTOS.stream().collect(Collectors.toMap(UserDTO::getId, u -> u));
        }
        return userMap;
    }

    @Override
    public PageDTO<ReplyVO> replyPageQuery(ReplyPageQuery query) {
        //1、校验问题id是否存在
        if (query.getQuestionId() == null && query.getAnswerId() == null) {
            throw new BadRequestException("问题id和回答id不能为空！");
        }
        //1.分页查询
        Page<InteractionReply> page = query()
                .eq(query.getQuestionId() != null,"question_id", query.getQuestionId())
                .eq("answer_id", query.getAnswerId() == null ? 0L : query.getAnswerId())//非0，就是评论
                .eq("hidden", false)
                .page(query.toMpPage( //先根据点赞数降排，点赞数相同，再按照创建时间升排
                        new OrderItem(Constant.DATA_FIELD_NAME_LIKED_TIME, false),
                        new OrderItem(Constant.DATA_FIELD_NAME_CREATE_TIME, true)));
        List<InteractionReply> records = page.getRecords();
        if(CollUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        Map<Long, UserDTO> userMap = getLongUserDTOMap(records);
        //5.封装
        List<ReplyVO> vos=new ArrayList<>();
        for (InteractionReply record : records) {
            ReplyVO vo = BeanUtils.copyBean(record, ReplyVO.class);
            vo.setCreateTime(LocalDateTime.now());
            UserDTO userDTO = userMap.get(record.getUserId());
            if(userDTO!=null&&!record.getAnonymity()){
                vo.setUserIcon(userDTO.getIcon());
                vo.setUserName(userDTO.getName());
                vo.setUserType(userDTO.getType());
            }
            UserDTO targetUserDTO = userMap.get(record.getTargetUserId());
            if(targetUserDTO!=null){
                vo.setTargetUserName(targetUserDTO.getName());
            }
            vos.add(vo);
        }
        return PageDTO.of(page,vos);
    }

    @Override
    @Transactional
    public void adminShowOrHidden(Long id, Boolean hidden) {
        //1、查询回答或评论
        InteractionReply interactionReply = this.getById(id);
        if (interactionReply == null) {
            throw new BadRequestException("该回答或评论不存在！");
        }
        //2.更新回答的隐藏状态
        InteractionReply reply = new InteractionReply();
        reply.setId(id);
        reply.setHidden(hidden);
        this.updateById(reply);
        //3、判断是回答还是评论 是评论则不需要处理  AnswerId为null是回答，否则是评论
        if (interactionReply.getAnswerId() != null) {
            //是评论
            return;
        }
        //4、如果是回答，则回答下的评论也要隐藏
        update().eq("answer_id",id)
                .set("hidden",hidden)
                .update();
    }
}
