package com.spd.system.service;

import java.util.List;
import com.spd.common.core.domain.entity.SysUser;

/**
 * 用户 业务层
 * 
 * @author spd
 */
public interface ISysUserService
{
    /**
     * 根据条件分页查询用户列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectUserList(SysUser user);

    /**
     * 按列表查询条件返回用户 ID（与 selectUserList 过滤一致，不分页）
     */
    List<Long> selectUserIdList(SysUser user);

    /**
     * 科室申领操作人候选：未选申请科室时为「无 sys_user_department 关联 ∪ 当前用户科室权限内科室人员」；选定申请科室后仅该科室下人员。
     *
     * @param applyDepartmentId 申请科室 fd_department.id，可为空
     */
    List<SysUser> selectUsersForDeptApplyOperator(Long applyDepartmentId);

    /**
     * 根据条件分页查询已分配用户角色列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectAllocatedList(SysUser user);

    /**
     * 根据条件分页查询未分配用户角色列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectUnallocatedList(SysUser user);

    /**
     * 通过用户名查询用户
     * 
     * @param userName 用户名
     * @return 用户对象信息
     */
    public SysUser selectUserByUserName(String userName);

    /**
     * 通过用户名与客户ID查询用户（租户登录）
     */
    public SysUser selectUserByUserNameAndCustomerId(String userName, String customerId);

    /**
     * 通过用户名查询用户（仅限无客户归属的平台用户）
     */
    public SysUser selectUserByUserNameNoCustomer(String userName);

    /** 有租户归属的同名用户列表（登录反查机构） */
    java.util.List<SysUser> selectTenantUsersByUserName(String userName);

    /** 用户名全局是否已占用 */
    boolean isUserNameTakenGlobally(String userName);

    /**
     * 通过用户ID查询用户
     * 
     * @param userId 用户ID
     * @return 用户对象信息
     */
    public SysUser selectUserById(Long userId);

    /**
     * 仅查询租户 customer_id，用于修正 Redis 登录态与库不一致（见 LoginUserTenantSyncFilter）。
     */
    String selectCustomerIdByUserId(Long userId);

    /**
     * 根据用户ID查询用户所属角色组
     * 
     * @param userName 用户名
     * @return 结果
     */
    public String selectUserRoleGroup(String userName);

    /**
     * 根据用户ID查询用户所属岗位组
     * 
     * @param userName 用户名
     * @return 结果
     */
    public String selectUserPostGroup(String userName);

    /**
     * 校验用户名称是否唯一
     * 
     * @param user 用户信息
     * @return 结果
     */
    public boolean checkUserNameUnique(SysUser user);

    /**
     * 校验手机号码是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    public boolean checkPhoneUnique(SysUser user);

    /**
     * 校验email是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    public boolean checkEmailUnique(SysUser user);

    /**
     * 校验用户是否允许操作
     * 
     * @param user 用户信息
     */
    public void checkUserAllowed(SysUser user);

    /**
     * 校验用户是否有数据权限
     * 
     * @param userId 用户id
     */
    public void checkUserDataScope(Long userId);

    /**
     * 新增用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int insertUser(SysUser user);

    /**
     * 注册用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    public boolean registerUser(SysUser user);

    /**
     * 修改用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int updateUser(SysUser user);

    /**
     * 用户授权角色
     * 
     * @param userId 用户ID
     * @param roleIds 角色组
     */
    public void insertUserAuth(Long userId, Long[] roleIds);

    /**
     * 修改用户状态
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int updateUserStatus(SysUser user);

    /**
     * 修改用户基本信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int updateUserProfile(SysUser user);

    /**
     * 修改用户头像
     * 
     * @param userName 用户名
     * @param avatar 头像地址
     * @return 结果
     */
    public boolean updateUserAvatar(String userName, String avatar);

    /**
     * 重置用户密码
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int resetPwd(SysUser user);

    /**
     * 重置用户密码
     * 
     * @param userName 用户名
     * @param password 密码
     * @return 结果
     */
    public int resetUserPwd(String userName, String password);

    /**
     * 通过用户ID删除用户
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public int deleteUserById(Long userId);

    /**
     * 批量删除用户信息
     * 
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    public int deleteUserByIds(Long[] userIds);

    /**
     * 导入用户数据
     * 
     * @param userList 用户数据列表
     * @param isUpdateSupport 是否更新支持，如果已存在，则进行更新数据
     * @param operName 操作用户
     * @return 结果
     */
    public String importUser(List<SysUser> userList, Boolean isUpdateSupport, String operName);

    /**
     * 通过用户ID查询菜单ID列表
     *
     * @param userId 用户ID
     * @return 菜单ID列表
     */
    public List<Long> selectMenuListByUserId(Long userId);

    /**
     * 批量更新用户名称简码（根据用户名称/昵称生成拼音首字母）
     *
     * @param userIds 用户ID集合
     */
    void updateReferred(List<Long> userIds);

    /**
     * 批量设置耗材工作组（sys_user_post）：先删后插，每人仅保留所选 postId
     *
     * @param userIds 用户 ID（去重、排除 1）
     * @param postId  岗位/工作组 ID
     * @return 成功写入关联条数
     */
    int batchSetUserWorkgroup(com.spd.system.dto.BatchWorkgroupRequest request);

    /**
     * 仅更新用户菜单权限（不修改 sys_user 主表及密码）
     */
    void updateUserMenusOnly(Long userId, Long[] menuIds);

    /**
     * 仅更新用户科室权限
     */
    void updateUserDepartmentsOnly(Long userId, Long[] departmentIds);

    /**
     * 仅更新用户仓库权限
     */
    void updateUserWarehousesOnly(Long userId, Long[] warehouseIds);

    /**
     * 仅更新用户消息提醒权限（warehouse / department / data）
     */
    void updateUserMessageReminderKeysOnly(Long userId, String[] messageReminderKeys, String[] messageReminderPopupKeys);

    /**
     * 仅更新用户首页设置权限（simple / full / purchase / warehouse / department）
     */
    void updateUserHomePageKeysOnly(Long userId, String[] homePageKeys);

    /**
     * 机构管理员批量修改本租户用户密码（排除平台 admin 与机构 super 账号）
     *
     * @param password 新密码明文
     * @return 成功更新用户数
     */
    int batchResetTenantPassword(String password);
}
