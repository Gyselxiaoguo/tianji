package com.tianji.learning.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 互动回复/评论表 实体类
 * 对应表 interaction_reply
 */
@Data
@TableName("interaction_reply")
public class InteractionReply implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属提问ID（关联 interaction_question.id）
     */
    private Long questionId;

    /**
     * 所属回答ID（可选，0表示直接回复提问，非0表示回复某条回答）
     * 默认值 0
     */
    private Long answerId;

    /**
     * 回复用户ID
     */
    private Long userId;

    /**
     * 回复内容
     */
    private String content;

    /**
     * 被回复的目标用户ID（0表示无指定用户）
     * 默认值 0
     */
    private Long targetUserId;

    /**
     * 被回复的目标回复ID（0表示直接回复提问/回答，非0表示楼中楼回复）
     * 默认值 0
     */
    private Long targetReplyId;

    /**
     * 回复次数（楼中楼回复计数）
     * 默认值 0
     */
    private Integer replyTimes;

    /**
     * 点赞次数
     * 默认值 0
     */
    private Integer likedTimes;

    /**
     * 是否隐藏
     * 1:隐藏 0:显示
     * 默认值 0
     */
    private Boolean hidden;

    /**
     * 是否匿名回复
     * 1:匿名 0:公开
     * 默认值 0
     */
    private Boolean anonymity;

    /**
     * 创建时间
     * 默认值为当前时间戳
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     * 默认值为当前时间戳
     */
    private LocalDateTime updateTime;
}