package com.tianji.promotion.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.promotion.domain.po.ExchangeCode;
import com.tianji.promotion.domain.query.CodeQuery;
import com.tianji.promotion.domain.vo.CodePageVO;
import com.tianji.promotion.service.IExchangeCodeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/codes")
@RequiredArgsConstructor
@Slf4j
@Api("兑换码相关接口")
public class ExchangeCodeController {
    private final IExchangeCodeService codeService;

    @GetMapping("/page")
    @ApiOperation("查询兑换码")
    public PageDTO<CodePageVO> pageQuery(CodeQuery query){
        return codeService.pageQuery(query);
    }
}
