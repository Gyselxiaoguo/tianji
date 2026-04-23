package com.tianji.learning.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.ReplyDTO;
import com.tianji.learning.domain.po.InteractionReply;
import com.tianji.learning.domain.query.ReplyPageQuery;
import com.tianji.learning.domain.vo.ReplyVO;

public interface IInteractionReplyService extends IService<InteractionReply> {
    void addReply(ReplyDTO replyDTO);

    PageDTO<ReplyVO> replyAdminPageQuery(ReplyPageQuery query);

    PageDTO<ReplyVO> replyPageQuery(ReplyPageQuery query);

    void adminShowOrHidden(Long id, Boolean hidden);
}
