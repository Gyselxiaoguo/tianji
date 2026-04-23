package com.tianji.learning.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tianji.learning.enums.QuestionStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 互动提问表 实体类
 * 对应表 interaction_question
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("interaction_question")
public class InteractionQuestion implements Serializable {

    private static final long serialVersionUID=1L;
    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 提问标题
     */
    private String title;

    /**
     * 提问描述/内容
     * 默认值为空字符串 ""
     */
    private String description;

    /**
     * 所属课程ID
     */
    private Long courseId;

    /**
     * 所属章节ID
     */
    private Long chapterId;

    /**
     * 所属小节ID
     */
    private Long sectionId;

    /**
     * 提问用户ID
     */
    private Long userId;

    /**
     * 最新回答ID
     */
    private Long latestAnswerId;

    /**
     * 回答次数
     * 默认值为 0
     */
    private Integer answerTimes;

    /**
     * 是否匿名提问
     * 1:匿名 0:公开
     * 默认值为 0
     */
    private Boolean anonymity;

    /**
     * 是否隐藏提问
     * 1:隐藏 0:显示
     * 默认值为 0
     */
    private Boolean hidden;

    /**
     * 状态
     * 自定义业务状态，默认值为 0
     */
    private QuestionStatus status;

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