package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.po.PointsBoard;
import com.tianji.learning.domain.query.PointsBoardQuery;
import com.tianji.learning.domain.vo.PointsBoardItemVO;
import com.tianji.learning.domain.vo.PointsBoardVO;
import com.tianji.learning.mapper.PointsBoardMapper;
import com.tianji.learning.service.IPointsBoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.tianji.learning.constants.RedisConstants.CREATE_SEASON_POINTS_TABLE_KEY_PREFIX;
import static com.tianji.learning.constants.RedisConstants.POINTS_BOARD_KEY_PREFIX;

@Service
@RequiredArgsConstructor
public class PointsBoardServiceImpl extends ServiceImpl<PointsBoardMapper, PointsBoard> implements IPointsBoardService {
    private final StringRedisTemplate redisTemplate;
    private final UserClient userClient;
    @Override
    public PointsBoardVO queryPointsBoardBySeason(PointsBoardQuery query) {
        //0.判断是否是当前赛季，season：0->当前赛季
        Long season = query.getSeason();
        boolean isCurrent = season==null||season==0;
        //1.查询我的排名&积分
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyyMM");
        String key=POINTS_BOARD_KEY_PREFIX+dtf.format(now);
        PointsBoard pointsBoard=isCurrent?getMyCurrentPointsBoard(key)://当前赛季(redis)
                                            getMyHistoryPointsBoard(season);//历史赛季（mysql)
        //2.查询排名&积分列表
        List<PointsBoard> pointsBoardList=isCurrent?getCurrentPointsBoard(key,query.getPageNo(),query.getPageSize())://当前赛季(redis)
                                                    getHistoryPointsBoard(query);//历史赛季（mysql)
        //3.封装
        PointsBoardVO vo = new PointsBoardVO();
        //3.1.我的排名&我的积分
        if(pointsBoard!=null){
            vo.setRank(pointsBoard.getRank());
            vo.setPoints(pointsBoard.getPoints());
        }
        //3.2.前100名
        if(CollUtils.isEmpty(pointsBoardList)){
            vo.setBoardList(CollUtils.emptyList());
            return vo;
        }
        List<PointsBoardItemVO> boardList=new ArrayList<>();

        List<Long> userIds = pointsBoardList.stream().map(PointsBoard::getUserId).collect(Collectors.toList());
        List<UserDTO> userDTOS = userClient.queryUserByIds(userIds);
        Map<Long, String> userMap = new HashMap<>();
        if(CollUtils.isNotEmpty(userDTOS)){
            userMap = userDTOS.stream().collect(Collectors.toMap(UserDTO::getId, UserDTO::getName));
        }

        for (PointsBoard board : pointsBoardList) {
            PointsBoardItemVO itemVO = new PointsBoardItemVO();
            itemVO.setRank(board.getRank());
            itemVO.setPoints(board.getPoints());
            if(!userMap.isEmpty()){
                itemVO.setName(userMap.get(board.getUserId()));
            }
            boardList.add(itemVO);
        }
        vo.setBoardList(boardList);
        return vo;
    }

    @Override
    public void createTableBySeasonId(Long seasonId) {
        getBaseMapper().createTable(CREATE_SEASON_POINTS_TABLE_KEY_PREFIX+seasonId);
    }

    private List<PointsBoard> getHistoryPointsBoard(PointsBoardQuery query) {
        return null;
    }

    @Override
    public List<PointsBoard> getCurrentPointsBoard(String key, Integer pageNo, Integer pageSize) {
        int from=(pageNo-1)*pageSize;
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet().reverseRangeWithScores(key, from, from + pageSize - 1);
        if(CollUtils.isEmpty(tuples)){
            return CollUtils.emptyList();
        }
        List<PointsBoard> pointsBoards=new ArrayList<>(tuples.size());
        int rank=from+1;
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            PointsBoard pointsBoard = new PointsBoard();
            //获得对应的用户id
            String value = tuple.getValue();
            Long userId=value==null?0L:Long.parseLong(value);
            pointsBoard.setUserId(userId);
            //获得对应的积分
            Integer points = tuple.getScore()==null?0:tuple.getScore().intValue();
            pointsBoard.setPoints(points);
            //排名
            pointsBoard.setRank(rank++);
            pointsBoards.add(pointsBoard);
        }
        return pointsBoards;
    }

    private PointsBoard getMyHistoryPointsBoard(Long season) {
        return null;
    }

    private PointsBoard getMyCurrentPointsBoard(String key) {
        String  userId = UserContext.getUser().toString();
        Double myPoints = redisTemplate.opsForZSet().score(key, userId);
        Long myRank = redisTemplate.opsForZSet().reverseRank(key, userId);
        PointsBoard pointsBoard = new PointsBoard();
        pointsBoard.setPoints(myPoints==null?0:myPoints.intValue());
        pointsBoard.setRank(myRank==null?0:myRank.intValue()+1);
        return pointsBoard;
    }
}
