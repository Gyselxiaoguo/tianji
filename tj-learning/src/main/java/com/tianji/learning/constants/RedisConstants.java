package com.tianji.learning.constants;

public interface RedisConstants {
    /***
     * 签到记录key的前缀：sign:uid:110:202604
     */
    //接口中定义的变量，天生默认修饰符：public static final
    String SIGN_RECORD_KEY_PREFIX="sign:uid:";

    /***
     * 积分排行榜key的前缀
     */
    String POINTS_BOARD_KEY_PREFIX="board:";

    /***
     * 创建赛季积分表前缀
     */
    String CREATE_SEASON_POINTS_TABLE_KEY_PREFIX="points_board_";
}
