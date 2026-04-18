package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户档案 Mapper
 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {

    /**
     * 根据设备ID查询绑定用户（一台设备对应一个活跃用户）
     *
     * @param deviceId 设备ID
     * @return 用户档案，未绑定则返回 null
     */
    @Select("SELECT * FROM user_profile WHERE device_id = #{deviceId} AND status = 1 AND deleted = 0 LIMIT 1")
    UserProfile selectByDeviceId(@Param("deviceId") String deviceId);

    /**
     * 根据业务编号查询用户
     *
     * @param userCode 用户业务编号
     * @return 用户档案
     */
    @Select("SELECT * FROM user_profile WHERE user_code = #{userCode} AND deleted = 0 LIMIT 1")
    UserProfile selectByUserCode(@Param("userCode") String userCode);
}
