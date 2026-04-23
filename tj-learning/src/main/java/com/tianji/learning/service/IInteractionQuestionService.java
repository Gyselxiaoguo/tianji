package com.tianji.learning.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.QuestionFormDTO;
import com.tianji.learning.domain.po.InteractionQuestion;
import com.tianji.learning.domain.query.QuestionAdminPageQuery;
import com.tianji.learning.domain.query.QuestionPageQuery;
import com.tianji.learning.domain.vo.QuestionAdminVO;
import com.tianji.learning.domain.vo.QuestionVO;

import javax.validation.Valid;

public interface IInteractionQuestionService extends IService<InteractionQuestion> {
    void addQuestion(QuestionFormDTO formDTO);

    PageDTO<QuestionVO> pageQuery(@Valid QuestionPageQuery query);

    QuestionVO queryById(Long id);

    PageDTO<QuestionAdminVO> adminPageQuery(@Valid QuestionAdminPageQuery query);

    void alterQuestion(Long id, QuestionFormDTO formDTO);

    void deleteQuestion(Long id);

    void adminShowOrHidden(Long id, Boolean hidden);

    QuestionAdminVO adminQueryById(Long id);
}
