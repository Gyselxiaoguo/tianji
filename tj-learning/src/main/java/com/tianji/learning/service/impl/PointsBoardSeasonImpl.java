package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.po.PointsBoardSeason;
import com.tianji.learning.domain.vo.PointsBoardSeasonVO;
import com.tianji.learning.mapper.PointsBoardSeasonMapper;
import com.tianji.learning.service.IPointsBoardSeasonService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PointsBoardSeasonImpl extends ServiceImpl<PointsBoardSeasonMapper, PointsBoardSeason> implements IPointsBoardSeasonService {
    @Override
    public List<PointsBoardSeasonVO> seasonList() {
        List<PointsBoardSeason> seasons = list();
        return BeanUtils.copyList(seasons, PointsBoardSeasonVO.class);
    }

    @Override
    public Long queryLastSeasonId(LocalDateTime time) {

        PointsBoardSeason season = query()
                .le("begin_time", time)
                .ge("end_time", time)
                .one();
        if(season==null){
            throw new BizIllegalException("时间有误！");
        }

        return season.getId();
    }
}
