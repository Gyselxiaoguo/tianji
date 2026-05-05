package com.tianji.learning.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.learning.domain.po.PointsBoardSeason;
import com.tianji.learning.domain.vo.PointsBoardSeasonVO;

import java.time.LocalDateTime;
import java.util.List;

public interface IPointsBoardSeasonService extends IService<PointsBoardSeason> {
    List<PointsBoardSeasonVO> seasonList();

    Long queryLastSeasonId(LocalDateTime time);
}
