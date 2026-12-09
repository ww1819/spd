package com.spd.system.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.validation.Validator;

import com.spd.system.domain.*;
import com.spd.system.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import com.spd.common.annotation.DataScope;
import com.spd.common.constant.UserConstants;
import com.spd.common.core.domain.entity.SysRole;
import com.spd.common.core.domain.entity.SysUser;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.PinyinUtils;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.bean.BeanValidators;
import com.spd.common.utils.spring.SpringUtils;
import com.spd.system.dto.BatchWorkgroupRequest;
import com.spd.system.service.ISysConfigService;
import com.spd.system.service.ISysMenuService;
import com.spd.system.service.ISysUserService;
import com.spd.system.service.ITenantScopeService;

/**
 * 用户 业务层处理
 *
 * @author spd
 */
@Service
public class SysUserServiceImpl implements ISysUserService
{
    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysPostMapper postMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysUserPostMapper userPostMapper;

    @Autowired
    private SysUserWarehouseMapper userWarehouseMapper;

    @Autowired
    private SysUserDepartmentMapper userDepartmentMapper;

    @Autowired
    private SysUserMenuMapper userMenuMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private ITenantScopeService tenantScopeService;

    @Autowired
    protected Validator validator;

    /**
     * 根据条件分页查询用户列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<SysUser> selectUserList(SysUser user)
    {
        String tid = SecurityUtils.resolveEffectiveTenantId(null);
        if (StringUtils.isNotEmpty(tid))
        {
            if (user == null)
            {
                user = new SysUser();
            }
            user.setCustomerId(tid);
        }
        List<SysUser> list = userMapper.selectUserList(user);
        fillHcPostIdsFromUserPost(list);
        return list;
    }

    @Override
    public List<SysUser> selectUsersForDeptApplyOperator(Long applyDepartmentId)
    {
        Long uid = SecurityUtils.getUserId();
        String customerId = SecurityUtils.requiredScopedTenantIdForSql();
        boolean unrestricted = tenantScopeService.isTenantSuper(uid, customerId);
        List<Long> deptScope = unrestricted ? null : tenantScopeService.resolveDepartmentScope(uid, customerId);
        List<Long> scopeList = deptScope != null ? deptScope : Collections.emptyList();

        if (!unrestricted && applyDepartmentId != null)
        {
            if (scopeList.isEmpty() || !scopeList.contains(applyDepartmentId))
            {
                return new ArrayList<>();
            }
        }

        if (unrestricted)
        {
            return userMapper.selectUsersForDeptApplyOperator(customerId, applyDepartmentId, null, true);
        }
        return userMapper.selectUsersForDeptApplyOperator(customerId, applyDepartmentId, scopeList, false);
    }

    /**
     * 用户列表 SQL 仅子查询带出 postName；补充 sys_user_post 的 postIds，供耗材前端列表/导出展示与筛选，避免 rows 中 postIds 恒为 null。
     */
    private void fillHcPostIdsFromUserPost(List<SysUser> list)
    {
        if (list == null || list.isEmpty())
        {
            return;
        }
        List<Long> userIds = list.stream().map(SysUser::getUserId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (userIds.isEmpty())
        {
            return;
        }
        List<SysUserPost> rows = userPostMapper.selectUserPostsByUserIds(userIds);
        if (rows == null || rows.isEmpty())
        {
            return;
        }
        Map<Long, List<Long>> uidToPosts = new HashMap<>();
        for (SysUserPost row : rows)
        {
            if (row.getUserId() == null || row.getPostId() == null)
            {
                continue;
            }
            uidToPosts.computeIfAbsent(row.getUserId(), k -> new ArrayList<>()).add(row.getPostId());
        }
        for (SysUser u : list)
        {
            List<Long> pids = uidToPosts.get(u.getUserId());
            if (pids != null && !pids.isEmpty())
            {
                u.setPostIds(pids.toArray(new Long[0]));
            }
        }
    }

    /**
     * 根据条件分页查询已分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<SysUser> selectAllocatedList(SysUser user)
    {
        String tid = SecurityUtils.resolveEffectiveTenantId(null);
        if (StringUtils.isNotEmpty(tid))
        {
            if (user == null)
            {
                user = new SysUser();
            }
            user.setCustomerId(tid);
        }
        return userMapper.selectAllocatedList(user);
    }

    /**
     * 根据条件分页查询未分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<SysUser> selectUnallocatedList(SysUser user)
    {
        String tid = SecurityUtils.resolveEffectiveTenantId(null);
        if (StringUtils.isNotEmpty(tid))
        {
            if (user == null)
            {
                user = new SysUser();
            }
            user.setCustomerId(tid);
        }
        return userMapper.selectUnallocatedList(user);
    }

    /**
     * 通过用户名查询用户
     *
     * @param userName 用户名
     * @return 用户对象信息
     */
    @Override
    public SysUser selectUserByUserName(String userName)
    {
        return userMapper.selectUserByUserName(userName);
    }

    @Override
    public SysUser selectUserByUserNameAndCustomerId(String userName, String customerId)
    {
        return userMapper.selectUserByUserNameAndCustomerId(userName, customerId);
    }

    @Override
    public SysUser selectUserByUserNameNoCustomer(String userName)
    {
        return userMapper.selectUserByUserNameNoCustomer(userName);
    }

    @Override
    public List<SysUser> selectTenantUsersByUserName(String userName)
    {
        return userMapper.selectTenantUsersByUserName(userName);
    }

    @Override
    public boolean isUserNameTakenGlobally(String userName)
    {
        if (StringUtils.isEmpty(userName))
        {
            return false;
        }
        return userMapper.countByUserName(userName) > 0;
    }

    /**
     * 通过用户ID查询用户
     *
     * @param userId 用户ID
     * @return 用户对象信息
     */
    @Override
    public SysUser selectUserById(Long userId)
    {
        return userMapper.selectUserById(userId);
    }

    @Override
    public String selectCustomerIdByUserId(Long userId)
    {
        if (userId == null)
        {
            return null;
        }
        return userMapper.selectCustomerIdByUserId(userId);
    }

    /**
     * 查询用户所属角色组
     *
     * @param userName 用户名
     * @return 结果
     */
    @Override
    public String selectUserRoleGroup(String userName)
    {
        List<SysRole> list = roleMapper.selectRolesByUserName(userName);
        if (CollectionUtils.isEmpty(list))
        {
            return StringUtils.EMPTY;
        }
        return list.stream().map(SysRole::getRoleName).collect(Collectors.joining(","));
    }

    /**
     * 查询用户所属岗位组
     *
     * @param userName 用户名
     * @return 结果
     */
    @Override
    public String selectUserPostGroup(String userName)
    {
        List<SysPost> list = postMapper.selectPostsByUserName(userName);
        if (CollectionUtils.isEmpty(list))
        {
            return StringUtils.EMPTY;
        }
        return list.stream().map(SysPost::getPostName).collect(Collectors.joining(","));
    }

    /**
     * 校验用户名称是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public boolean checkUserNameUnique(SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkUserNameUnique(user);
        if (StringUtils.isNotNull(info) && !userId.equals(info.getUserId()))
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 校验手机号码是否唯一
     *
     * @param user 用户信息
     * @return
     */
    @Override
    public boolean checkPhoneUnique(SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkPhoneUnique(user.getPhonenumber());
        if (StringUtils.isNotNull(info) && info.getUserId().longValue() != userId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 校验email是否唯一
     *
     * @param user 用户信息
     * @return
     */
    @Override
    public boolean checkEmailUnique(SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkEmailUnique(user.getEmail());
        if (StringUtils.isNotNull(info) && info.getUserId().longValue() != userId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 校验用户是否允许操作
     *
     * @param user 用户信息
     */
    @Override
    public void checkUserAllowed(SysUser user)
    {
        if (StringUtils.isNotNull(user.getUserId()) && user.isAdmin())
        {
            throw new ServiceException("不允许操作超级管理员用户");
        }
    }

    /**
     * 校验用户是否有数据权限（不做部门数据范围校验，仅校验：管理员放行；租户用户仅可访问同客户用户；平台用户仅校验用户存在）
     *
     * @param userId 用户id
     */
    @Override
    public void checkUserDataScope(Long userId)
    {
        if (SysUser.isAdmin(SecurityUtils.getUserId()))
        {
            return;
        }
        // 新增用户时无 userId，直接放行
        if (userId == null)
        {
            return;
        }
        SysUser target = userMapper.selectUserById(userId);
        if (target == null)
        {
            throw new ServiceException("没有权限访问用户数据！");
        }
        com.spd.common.core.domain.model.LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser == null || loginUser.getUser() == null)
        {
            throw new ServiceException("没有权限访问用户数据！");
        }
        String myCustomerId = loginUser.getUser().getCustomerId() != null ? loginUser.getUser().getCustomerId().trim() : "";
        String targetCustomerId = target.getCustomerId() != null ? target.getCustomerId().trim() : "";
        // 租户用户只能访问同一客户下的用户；平台用户（无 customerId）可访问平台用户
        if (StringUtils.isNotEmpty(myCustomerId))
        {
            if (!StringUtils.isNotEmpty(targetCustomerId) || !myCustomerId.equals(targetCustomerId))
            {
                throw new ServiceException("没有权限访问用户数据！");
            }
        }
    }

    /**
     * 新增保存用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional
    public int insertUser(SysUser user)
    {
        // 新增用户信息
        int rows = userMapper.insertUser(user);
        // 新增用户岗位关联
        insertUserPost(user);
        // 新增用户与角色管理
        insertUserRole(user);
        // 新增角色 - 已禁用，不再自动创建角色
        // insertRole(user);
        // 新增用户仓库关联
        insertUserWarehouse(user);
        // 新增用户科室关联
        insertUserDepartment(user);
        return rows;
    }

    /**
     * 注册用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public boolean registerUser(SysUser user)
    {
        return userMapper.insertUser(user) > 0;
    }

    /**
     * 修改保存用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional
    public int updateUser(SysUser user)
    {
        Long userId = user.getUserId();
        log.debug("更新用户信息 - userId: {}, menuIdsCount: {}", userId, user.getMenuIds() != null ? user.getMenuIds().length : 0);
        // 删除用户与角色关联
        userRoleMapper.deleteUserRoleByUserId(userId);
        // 新增用户与角色管理
        insertUserRole(user);
        // 删除用户与岗位关联
        userPostMapper.deleteUserPostByUserId(userId);
        // 删除用户与仓库关联
        userWarehouseMapper.deleteUserWarehouseByUserId(userId);
        // 删除用户与科室关联
        userDepartmentMapper.deleteUserDepartmentByUserId(userId);
        if (StringUtils.isEmpty(user.getCustomerId())) {
            userMenuMapper.deleteUserMenuByUserId(userId, null);
        } else if (user.getMenuIds() != null) {
            userMenuMapper.deleteUserMenuByUserId(userId, user.getCustomerId());
        }
        log.debug("已处理用户菜单关联清理 - userId: {}", userId);

        // 新增用户与岗位管理
        insertUserPost(user);
        // 新增用户仓库关联
        insertUserWarehouse(user);
        // 新增用户科室关联
        insertUserDepartment(user);
        // 新增用户菜单关联
        insertUserMenu(user);
        return userMapper.updateUser(user);
    }

    /**
     * 用户授权角色
     *
     * @param userId 用户ID
     * @param roleIds 角色组
     */
    @Override
    @Transactional
    public void insertUserAuth(Long userId, Long[] roleIds)
    {
        userRoleMapper.deleteUserRoleByUserId(userId);
        insertUserRole(userId, roleIds);
    }

    /**
     * 修改用户状态
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public int updateUserStatus(SysUser user)
    {
        return userMapper.updateUser(user);
    }

    /**
     * 修改用户基本信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public int updateUserProfile(SysUser user)
    {
        return userMapper.updateUser(user);
    }

    /**
     * 修改用户头像
     *
     * @param userName 用户名
     * @param avatar 头像地址
     * @return 结果
     */
    @Override
    public boolean updateUserAvatar(String userName, String avatar)
    {
        return userMapper.updateUserAvatar(userName, avatar) > 0;
    }

    /**
     * 重置用户密码
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public int resetPwd(SysUser user)
    {
        return userMapper.updateUser(user);
    }

    /**
     * 重置用户密码
     *
     * @param userName 用户名
     * @param password 密码
     * @return 结果
     */
    @Override
    public int resetUserPwd(String userName, String password)
    {
        return userMapper.resetUserPwd(userName, password);
    }

    /**
     * 新增角色
     * @param user
     */
    public void insertRole(SysUser user){
        SysRole role = new SysRole();
        role.setRoleName(user.getUserName());
        role.setStatus("0");
        role.setRoleSort(2);
        role.setCreateBy(SecurityUtils.getUserIdStr());
            role.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        role.setUpdateTime(new Date());
        roleMapper.insertRole(role);
    }

    /**
     * 新增用户角色信息
     *
     * @param user 用户对象
     */
    public void insertUserRole(SysUser user)
    {
        this.insertUserRole(user.getUserId(), user.getRoleIds());
    }

    /**
     * 新增用户岗位信息
     *
     * @param user 用户对象
     */
    public void insertUserPost(SysUser user)
    {
        Long[] posts = user.getPostIds();
        if (StringUtils.isNotEmpty(posts))
        {
            // 新增用户与岗位管理
            List<SysUserPost> list = new ArrayList<SysUserPost>(posts.length);
            for (Long postId : posts)
            {
                SysUserPost up = new SysUserPost();
                up.setUserId(user.getUserId());
                up.setPostId(postId);
                String tenantForPost = user.getCustomerId();
                if (StringUtils.isEmpty(tenantForPost))
                {
                    tenantForPost = SecurityUtils.resolveEffectiveTenantId(null);
                }
                up.setTenantId(tenantForPost);
                list.add(up);
            }
            userPostMapper.batchUserPost(list);
        }
    }

    /**
     * 新增用户仓库信息
     * @param user
     */
    public void insertUserWarehouse(SysUser user){
        Long[] warehouseIds = user.getWarehouseIds();
        if (StringUtils.isNotEmpty(warehouseIds))
        {
            String tenantId = resolveUserTenantId(user);
            List<SysUserWarehouse> list = new ArrayList<SysUserWarehouse>(warehouseIds.length);
            for (Long warehouseId : warehouseIds)
            {
                SysUserWarehouse uw = new SysUserWarehouse();
                uw.setUserId(user.getUserId());
                uw.setWarehouseId(warehouseId);
                uw.setStatus(0);
                if (StringUtils.isNotEmpty(tenantId))
                {
                    uw.setTenantId(tenantId);
                }
                list.add(uw);
            }
            userWarehouseMapper.batchUserWarehouse(list);
        }
    }

    private String resolveUserTenantId(SysUser user)
    {
        if (user == null)
        {
            return SecurityUtils.resolveEffectiveTenantId(null);
        }
        if (StringUtils.isNotEmpty(user.getCustomerId()))
        {
            return user.getCustomerId();
        }
        if (user.getUserId() != null)
        {
            SysUser db = userMapper.selectUserById(user.getUserId());
            if (db != null && StringUtils.isNotEmpty(db.getCustomerId()))
            {
                return db.getCustomerId();
            }
        }
        return SecurityUtils.resolveEffectiveTenantId(null);
    }

    /**
     * 新增用户科室信息
     * @param user
     */
    public void insertUserDepartment(SysUser user){
        Long[] departmentIds = user.getDepartmentIds();
        if (StringUtils.isNotEmpty(departmentIds))
        {
            String tenantId = resolveUserTenantId(user);
            List<SysUserDepartment> list = new ArrayList<SysUserDepartment>(departmentIds.length);
            for (Long departmentId : departmentIds)
            {
                SysUserDepartment ud = new SysUserDepartment();
                ud.setUserId(user.getUserId());
                ud.setDepartmentId(departmentId);
                ud.setStatus(0);
                if (StringUtils.isNotEmpty(tenantId))
                {
                    ud.setTenantId(tenantId);
                }
                list.add(ud);
            }
            userDepartmentMapper.batchUserDepartment(list);
        }
    }

    /**
     * 新增用户菜单信息：平台用户写入 sys_user_menu；租户用户数字 ID 写入 sys_user_menu。
     */
    public void insertUserMenu(SysUser user) {
        String[] menuIds = user.getMenuIds();
        log.debug("保存用户菜单权限 - userId: {}, menuIds长度: {}", user.getUserId(), menuIds != null ? menuIds.length : 0);
        if (menuIds == null) {
            return;
        }
        Long uid = user.getUserId();
        if (StringUtils.isNotEmpty(user.getCustomerId())) {
            String tenantIdForHc = StringUtils.trimToNull(user.getCustomerId());
            if (tenantIdForHc == null) {
                tenantIdForHc = StringUtils.trimToNull(SecurityUtils.getCustomerId());
            }
            List<SysUserMenu> materialRows = new ArrayList<>();
            for (String raw : menuIds) {
                if (StringUtils.isEmpty(raw)) {
                    continue;
                }
                try {
                    long mid = Long.parseLong(raw.trim());
                    if (mid > 0) {
                        SysUserMenu um = new SysUserMenu();
                        um.setUserId(uid);
                        um.setMenuId(mid);
                        um.setTenantId(tenantIdForHc);
                        materialRows.add(um);
                    }
                } catch (NumberFormatException ignored) {
                    log.debug("跳过非数字 menuId - userId: {}", uid);
                }
            }
            if (!materialRows.isEmpty()) {
                List<Long> mids = new ArrayList<>();
                for (SysUserMenu um : materialRows) {
                    mids.add(um.getMenuId());
                }
                List<Long> scoped = menuService.filterMenuIdsUnderCustomerHcScope(tenantIdForHc, mids);
                if (scoped.isEmpty() && !mids.isEmpty())
                {
                    throw new ServiceException("菜单权限必须在客户菜单权限范围内，请从客户已分配菜单中选择");
                }
                List<Long> expanded = menuService.expandMenuIdsWithAncestorsForTenant(scoped);
                List<SysUserMenu> toSave = new ArrayList<>();
                for (Long mid : expanded) {
                    if (mid == null || mid <= 0) {
                        continue;
                    }
                    SysUserMenu um = new SysUserMenu();
                    um.setUserId(uid);
                    um.setMenuId(mid);
                    um.setTenantId(tenantIdForHc);
                    toSave.add(um);
                }
                if (!toSave.isEmpty()) {
                    userMenuMapper.batchUserMenu(toSave);
                    log.debug("保存用户菜单权限成功 - userId: {}, 保存数量: {}", user.getUserId(), toSave.size());
                }
            }
            return;
        }
        try {
            List<SysUserMenu> list = new ArrayList<>(menuIds.length);
            for (String menuIdStr : menuIds) {
                if (StringUtils.isEmpty(menuIdStr)) continue;
                try {
                    long menuId = Long.parseLong(menuIdStr.trim());
                    if (menuId > 0) {
                        SysUserMenu um = new SysUserMenu();
                        um.setUserId(user.getUserId());
                        um.setMenuId(menuId);
                        // 平台用户：无租户
                        um.setTenantId(null);
                        list.add(um);
                    }
                } catch (NumberFormatException e) {
                    log.debug("跳过非数字 menuId - userId: {}, menuId: {}", user.getUserId(), menuIdStr);
                }
            }
            if (!list.isEmpty()) {
                userMenuMapper.batchUserMenu(list);
                log.debug("保存用户菜单权限成功 - userId: {}, 保存数量: {}", user.getUserId(), list.size());
            }
        } catch (Exception e) {
            log.error("保存用户菜单权限异常 - userId: {}, 错误: {}", user.getUserId(), e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserMenusOnly(Long userId, Long[] menuIds) {
        checkUserDataScope(userId);
        SysUser user = userMapper.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        checkUserAllowed(user);
        String[] menuIdStrs = toMenuIdStrings(menuIds);
        if (menuIdStrs == null || menuIdStrs.length == 0) {
            throw new ServiceException("菜单权限不能为空");
        }
        if (StringUtils.isNotEmpty(user.getCustomerId()) && menuIds != null && menuIds.length > 0)
        {
            List<Long> scoped = menuService.filterMenuIdsUnderCustomerHcScope(user.getCustomerId(),
                java.util.Arrays.asList(menuIds));
            if (scoped.isEmpty())
            {
                throw new ServiceException("菜单权限必须在客户菜单权限范围内，请从客户已分配菜单中选择");
            }
            menuIds = scoped.toArray(new Long[0]);
            menuIdStrs = toMenuIdStrings(menuIds);
        }
        user.setMenuIds(menuIdStrs);
        if (StringUtils.isEmpty(user.getCustomerId())) {
            userMenuMapper.deleteUserMenuByUserId(userId, null);
        } else {
            userMenuMapper.deleteUserMenuByUserId(userId, user.getCustomerId());
        }
        insertUserMenu(user);
        log.debug("仅更新用户菜单权限 - userId: {}, count: {}", userId, menuIdStrs.length);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserDepartmentsOnly(Long userId, Long[] departmentIds) {
        checkUserDataScope(userId);
        SysUser user = userMapper.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        checkUserAllowed(user);
        userDepartmentMapper.deleteUserDepartmentByUserId(userId);
        user.setDepartmentIds(departmentIds != null ? departmentIds : new Long[0]);
        insertUserDepartment(user);
        log.debug("仅更新用户科室权限 - userId: {}", userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserWarehousesOnly(Long userId, Long[] warehouseIds) {
        checkUserDataScope(userId);
        SysUser user = userMapper.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        checkUserAllowed(user);
        userWarehouseMapper.deleteUserWarehouseByUserId(userId);
        user.setWarehouseIds(warehouseIds != null ? warehouseIds : new Long[0]);
        insertUserWarehouse(user);
        log.debug("仅更新用户仓库权限 - userId: {}", userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserMessageReminderKeysOnly(Long userId, String[] messageReminderKeys, String[] messageReminderPopupKeys) {
        checkUserDataScope(userId);
        SysUser user = userMapper.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        checkUserAllowed(user);
        String keys = joinMessageReminderKeys(messageReminderKeys);
        java.util.LinkedHashSet<String> authSet = new java.util.LinkedHashSet<>();
        if (messageReminderKeys != null) {
            for (String k : messageReminderKeys) {
                if (k == null) {
                    continue;
                }
                String t = k.trim().toLowerCase();
                if ("warehouse".equals(t) || "department".equals(t) || "data".equals(t)) {
                    authSet.add(t);
                }
            }
        }
        java.util.LinkedHashSet<String> popupSet = new java.util.LinkedHashSet<>();
        if (messageReminderPopupKeys != null) {
            for (String k : messageReminderPopupKeys) {
                if (k == null) {
                    continue;
                }
                String t = k.trim().toLowerCase();
                if (authSet.contains(t)) {
                    popupSet.add(t);
                }
            }
        }
        String popupKeys = popupSet.isEmpty() ? "" : String.join(",", popupSet);
        userMapper.updateUserMessageReminderKeys(userId, keys, popupKeys);
        log.debug("仅更新用户消息提醒权限 - userId: {}, keys: {}, popupKeys: {}", userId, keys, popupKeys);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserHomePageKeysOnly(Long userId, String[] homePageKeys) {
        checkUserDataScope(userId);
        SysUser user = userMapper.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        checkUserAllowed(user);
        String keys = joinHomePageKeys(homePageKeys);
        userMapper.updateUserHomePageKeys(userId, keys);
        log.debug("仅更新用户首页设置权限 - userId: {}, keys: {}", userId, keys);
    }

    /** 规范化并拼接消息提醒 keys；空数组存空串表示明确未授权任何项 */
    public static String joinMessageReminderKeys(String[] keys) {
        if (keys == null || keys.length == 0) {
            return "";
        }
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String k : keys) {
            if (k == null) {
                continue;
            }
            String t = k.trim().toLowerCase();
            if ("warehouse".equals(t) || "department".equals(t) || "data".equals(t)) {
                set.add(t);
            }
        }
        if (set.isEmpty()) {
            return "";
        }
        return String.join(",", set);
    }

    public static String[] splitMessageReminderKeys(String raw) {
        if (raw == null) {
            return null;
        }
        String t = raw.trim();
        if (t.isEmpty()) {
            return new String[0];
        }
        String[] parts = t.split(",");
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String p : parts) {
            if (p == null) {
                continue;
            }
            String k = p.trim().toLowerCase();
            if ("warehouse".equals(k) || "department".equals(k) || "data".equals(k)) {
                set.add(k);
            }
        }
        return set.toArray(new String[0]);
    }

    /** 允许的首页 keys：simple=默认，full=完整，purchase/warehouse/department=角色首页 */
    private static final java.util.Set<String> HOME_PAGE_KEY_ALLOW = new java.util.HashSet<>(
        java.util.Arrays.asList("simple", "full", "purchase", "warehouse", "department"));

    /** 规范化并拼接首页 keys；空数组存空串表示未单独授权（前端默认「默认」首页） */
    public static String joinHomePageKeys(String[] keys) {
        if (keys == null || keys.length == 0) {
            return "";
        }
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String k : keys) {
            if (k == null) {
                continue;
            }
            String t = k.trim().toLowerCase();
            if ("complete".equals(t)) {
                t = "full";
            }
            if (HOME_PAGE_KEY_ALLOW.contains(t)) {
                set.add(t);
            }
        }
        if (set.isEmpty()) {
            return "";
        }
        return String.join(",", set);
    }

    public static String[] splitHomePageKeys(String raw) {
        if (raw == null) {
            return null;
        }
        String t = raw.trim();
        if (t.isEmpty()) {
            return new String[0];
        }
        String[] parts = t.split(",");
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String p : parts) {
            if (p == null) {
                continue;
            }
            String k = p.trim().toLowerCase();
            if ("complete".equals(k)) {
                k = "full";
            }
            if (HOME_PAGE_KEY_ALLOW.contains(k)) {
                set.add(k);
            }
        }
        return set.toArray(new String[0]);
    }

    private static String[] toMenuIdStrings(Long[] menuIds) {
        if (menuIds == null || menuIds.length == 0) {
            return new String[0];
        }
        List<String> list = new ArrayList<>();
        for (Long id : menuIds) {
            if (id != null && id > 0) {
                list.add(String.valueOf(id));
            }
        }
        return list.toArray(new String[0]);
    }

    private static boolean containsMaterialMenuId(String[] menuIds) {
        if (menuIds == null) {
            return false;
        }
        for (String raw : menuIds) {
            if (StringUtils.isEmpty(raw)) {
                continue;
            }
            try {
                long mid = Long.parseLong(raw.trim());
                if (mid > 0) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return false;
    }

    /**
     * 新增用户角色信息
     *
     * @param userId 用户ID
     * @param roleIds 角色组
     */
    public void insertUserRole(Long userId, Long[] roleIds)
    {
        if (StringUtils.isNotEmpty(roleIds))
        {
            // 新增用户与角色管理
            List<SysUserRole> list = new ArrayList<SysUserRole>(roleIds.length);
            for (Long roleId : roleIds)
            {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                list.add(ur);
            }
            userRoleMapper.batchUserRole(list);
        }
    }

    /**
     * 通过用户ID删除用户
     *
     * @param userId 用户ID
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteUserById(Long userId)
    {
        SysUser user = userMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("用户不存在");
        }
        assertUserNoBusinessUsage(user);
        // 删除用户与角色关联
        userRoleMapper.deleteUserRoleByUserId(userId);
        // 删除用户与岗位表
        userPostMapper.deleteUserPostByUserId(userId);
        return userMapper.deleteUserById(userId, SecurityUtils.getUserIdStr());
    }

    /**
     * 批量删除用户信息
     *
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteUserByIds(Long[] userIds)
    {
        for (Long userId : userIds)
        {
            checkUserAllowed(new SysUser(userId));
            checkUserDataScope(userId);
            SysUser user = userMapper.selectUserById(userId);
            if (user != null)
            {
                assertUserNoBusinessUsage(user);
            }
        }
        // 删除用户与角色关联
        userRoleMapper.deleteUserRole(userIds);
        // 删除用户与岗位关联
        userPostMapper.deleteUserPost(userIds);
        return userMapper.deleteUserByIds(userIds);
    }

    /**
     * 导入用户数据
     *
     * @param userList 用户数据列表
     * @param isUpdateSupport 是否更新支持，如果已存在，则进行更新数据
     * @param operName 操作用户
     * @return 结果
     */
    @Override
    public String importUser(List<SysUser> userList, Boolean isUpdateSupport, String operName)
    {
        if (StringUtils.isNull(userList) || userList.size() == 0)
        {
            throw new ServiceException("导入用户数据不能为空！");
        }
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        String password = configService.selectConfigByKey("sys.user.initPassword");
        String tenantCustomerId = SecurityUtils.getCustomerId();
        for (SysUser user : userList)
        {
            try
            {
                if (StringUtils.isEmpty(user.getCustomerId()) && StringUtils.isNotEmpty(tenantCustomerId))
                {
                    user.setCustomerId(tenantCustomerId);
                }
                // 与 uk_sys_user_name_customer 一致：按租户+登录名判重（含已软删用户，避免插入撞唯一索引）
                SysUser u = userMapper.checkUserNameUnique(user);
                if (StringUtils.isNull(u))
                {
                    BeanValidators.validateWithException(validator, user);
                    user.setPassword(SecurityUtils.encryptPassword(password));
                    user.setCreateBy(operName);
                    String __name = StringUtils.isNotEmpty(user.getNickName()) ? user.getNickName() : user.getUserName();
                    if (StringUtils.isNotEmpty(__name)) {
                        user.setReferredName(PinyinUtils.getPinyinInitials(__name));
                    }
                    userMapper.insertUser(user);
                    successNum++;
                    successMsg.append("<br/>" + successNum + "、账号 " + user.getUserName() + " 导入成功");
                }
                else if (isUpdateSupport)
                {
                    BeanValidators.validateWithException(validator, user);
                    checkUserAllowed(u);
                    checkUserDataScope(u.getUserId());
                    user.setUserId(u.getUserId());
                    user.setUpdateBy(operName);
                    String __name2 = StringUtils.isNotEmpty(user.getNickName()) ? user.getNickName() : user.getUserName();
                    if (StringUtils.isNotEmpty(__name2)) {
                        user.setReferredName(PinyinUtils.getPinyinInitials(__name2));
                    }
                    userMapper.updateUser(user);
                    successNum++;
                    successMsg.append("<br/>" + successNum + "、账号 " + user.getUserName() + " 更新成功");
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>" + failureNum + "、账号 " + user.getUserName() + " 已存在");
                }
            }
            catch (Exception e)
            {
                failureNum++;
                String msg = "<br/>" + failureNum + "、账号 " + user.getUserName() + " 导入失败：";
                failureMsg.append(msg + e.getMessage());
                log.error(msg, e);
            }
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "很抱歉，导入失败！共 " + failureNum + " 条数据格式不正确，错误如下：");
            throw new ServiceException(failureMsg.toString());
        }
        else
        {
            successMsg.insert(0, "恭喜您，数据已全部导入成功！共 " + successNum + " 条，数据如下：");
        }
        return successMsg.toString();
    }

    /**
     * 通过用户ID查询菜单ID列表
     *
     * @param userId 用户ID
     * @return 菜单ID列表
     */
    @Override
    public List<Long> selectMenuListByUserId(Long userId)
    {
        List<Long> menuIds = userMenuMapper.selectMenuListByUserId(userId);
        log.debug("获取用户菜单权限 - userId: {}, menuIdsCount: {}", userId, menuIds != null ? menuIds.size() : 0);
        return menuIds != null ? menuIds : new ArrayList<>();
    }

    /**
     * 批量更新用户名称简码（根据用户名称/昵称生成拼音首字母）
     */
    @Override
    public void updateReferred(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            SysUser user = userMapper.selectUserById(userId);
            if (user == null) {
                continue;
            }
            String name = user.getNickName();
            if (StringUtils.isEmpty(name)) {
                name = user.getUserName();
            }
            if (StringUtils.isEmpty(name)) {
                continue;
            }
            user.setReferredName(PinyinUtils.getPinyinInitials(name));
            userMapper.updateUser(user);
        }
    }

    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<Long> selectUserIdList(SysUser user)
    {
        String tid = SecurityUtils.resolveEffectiveTenantId(null);
        if (StringUtils.isNotEmpty(tid))
        {
            if (user == null)
            {
                user = new SysUser();
            }
            user.setCustomerId(tid);
        }
        List<Long> ids = userMapper.selectUserIdList(user);
        return ids != null ? ids : new ArrayList<>();
    }

    /**
     * 批量设置耗材工作组（sys_user_post）：先删后插，每人仅保留所选 postId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchSetUserWorkgroup(BatchWorkgroupRequest request)
    {
        if (request == null)
        {
            throw new ServiceException("请求参数不能为空");
        }
        List<Long> userIds = resolveBatchWorkgroupUserIds(request);
        return doBatchSetUserWorkgroup(userIds, request.getPostId());
    }

    private List<Long> resolveBatchWorkgroupUserIds(BatchWorkgroupRequest request)
    {
        if (Boolean.TRUE.equals(request.getUpdateAll()))
        {
            SysUser query = request.getQueryCriteria();
            if (query == null)
            {
                throw new ServiceException("查询条件不能为空");
            }
            return SpringUtils.getBean(ISysUserService.class).selectUserIdList(query);
        }
        List<Long> userIds = request.getUserIds();
        if (userIds == null || userIds.isEmpty())
        {
            throw new ServiceException("请至少选择一名用户");
        }
        List<Long> ids = new ArrayList<>();
        for (Long id : userIds)
        {
            if (id != null)
            {
                ids.add(id);
            }
        }
        return ids;
    }

    private int doBatchSetUserWorkgroup(List<Long> userIds, Long postId)
    {
        if (userIds == null || userIds.isEmpty())
        {
            throw new ServiceException("当前没有可设置的用户");
        }
        if (postId == null)
        {
            throw new ServiceException("请选择工作组");
        }
        SysPost post = postMapper.selectPostById(postId);
        if (post == null || !"0".equals(post.getStatus()))
        {
            throw new ServiceException("工作组不存在或已停用");
        }
        String operatorTenant = StringUtils.trimToNull(SecurityUtils.getCustomerId());
        if (operatorTenant != null)
        {
            String pt = StringUtils.trimToNull(post.getTenantId());
            if (pt == null || !operatorTenant.equals(pt))
            {
                throw new ServiceException("只能选择本租户下的工作组");
            }
        }
        LinkedHashSet<Long> distinct = new LinkedHashSet<>();
        for (Long uid : userIds)
        {
            if (uid == null || uid == 1L)
            {
                continue;
            }
            distinct.add(uid);
        }
        if (distinct.isEmpty())
        {
            throw new ServiceException("没有可设置的用户");
        }
        List<SysUserPost> toInsert = new ArrayList<>(distinct.size());
        for (Long uid : distinct)
        {
            checkUserDataScope(uid);
            SysUser u = userMapper.selectUserById(uid);
            if (u == null || !"0".equals(u.getDelFlag()))
            {
                continue;
            }
            String uc = StringUtils.trimToNull(u.getCustomerId());
            if (operatorTenant != null)
            {
                if (!operatorTenant.equals(uc))
                {
                    throw new ServiceException("只能为本租户用户设置工作组：" + u.getUserName());
                }
            }
            else
            {
                String pTenant = StringUtils.trimToNull(post.getTenantId());
                if (uc != null && (pTenant == null || !uc.equals(pTenant)))
                {
                    throw new ServiceException("工作组「" + post.getPostName() + "」与账号「" + u.getUserName() + "」的租户不一致");
                }
            }
            SysUserPost up = new SysUserPost();
            up.setUserId(uid);
            up.setPostId(postId);
            up.setTenantId(uc != null ? uc : operatorTenant);
            toInsert.add(up);
        }
        if (toInsert.isEmpty())
        {
            return 0;
        }
        Long[] delArr = distinct.toArray(new Long[0]);
        userPostMapper.deleteUserPost(delArr);
        userPostMapper.batchUserPost(toInsert);
        return toInsert.size();
    }

    private void assertUserNoBusinessUsage(SysUser user)
    {
        if (user == null || user.getUserId() == null)
        {
            return;
        }
        String tenantId = StringUtils.trimToNull(user.getCustomerId());
        if (userMapper.countUserBusinessUsage(user.getUserId(), tenantId) > 0)
        {
            throw new ServiceException("该用户已发生业务数据（申领、申购、出入库/盘点、批量消耗等），不允许删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchResetTenantPassword(String password)
    {
        Long currentUserId = SecurityUtils.getUserId();
        String customerId = StringUtils.trimToEmpty(SecurityUtils.resolveEffectiveTenantId(null));
        if (StringUtils.isEmpty(customerId))
        {
            throw new ServiceException("仅租户用户可执行批量修改密码");
        }
        if (!tenantScopeService.isTenantSuper(currentUserId, customerId))
        {
            throw new ServiceException("仅机构管理员可执行批量修改密码");
        }
        String pwd = StringUtils.trimToEmpty(password);
        if (StringUtils.isEmpty(pwd) || pwd.length() < 5 || pwd.length() > 20)
        {
            throw new ServiceException("密码长度必须介于 5 和 20 之间");
        }
        SysUser query = new SysUser();
        query.setCustomerId(customerId);
        List<SysUser> users = userMapper.selectUserList(query);
        if (users == null || users.isEmpty())
        {
            return 0;
        }
        String encrypted = SecurityUtils.encryptPassword(pwd);
        String updateBy = SecurityUtils.getUserIdStr();
        int count = 0;
        for (SysUser u : users)
        {
            if (u == null || u.getUserId() == null || isBatchPasswordProtectedUser(u, customerId))
            {
                continue;
            }
            SysUser update = new SysUser();
            update.setUserId(u.getUserId());
            update.setPassword(encrypted);
            update.setUpdateBy(updateBy);
            count += userMapper.updateUser(update);
        }
        return count;
    }

    /** 批量改密时跳过平台 admin 与机构 super 账号 */
    private boolean isBatchPasswordProtectedUser(SysUser user, String customerId)
    {
        if (SysUser.isAdmin(user.getUserId()))
        {
            return true;
        }
        if ("admin".equalsIgnoreCase(StringUtils.trimToEmpty(user.getUserName())))
        {
            return true;
        }
        return tenantScopeService.isTenantSuper(user.getUserId(), customerId);
    }
}
