package com.spd.common.core.domain.entity;

import java.util.Date;
import java.util.List;
import javax.validation.constraints.*;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.spd.common.annotation.Excel;
import com.spd.common.annotation.Excel.ColumnType;
import com.spd.common.annotation.Excel.Type;
import com.spd.common.annotation.Excels;
import com.spd.common.core.domain.BaseEntity;
import com.spd.common.xss.Xss;

/**
 * 用户对象 sys_user
 *
 * @author spd
 */
public class SysUser extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 用户ID */
    @Excel(name = "用户序号", cellType = ColumnType.NUMERIC, prompt = "用户编号")
    private Long userId;

    /** 部门ID */
    @Excel(name = "部门编号", type = Type.IMPORT)
    private Long deptId;

    /** 客户ID（SaaS租户，归属客户） */
    private String customerId;

    /** HIS 系统用户ID（对接 HIS 等） */
    @Excel(name = "HIS系统ID", width = 22, prompt = "与 HIS 用户主键对接时使用")
    private String hisId;

    /** 用户账号 */
    @Excel(name = "登录名称")
    private String userName;

    /** 用户昵称 */
    @Excel(name = "用户名称")
    private String nickName;

    /** 拼音简码 */
    @Excel(name = "简码")
    private String referredName;

    /** 用户邮箱 */
    @Excel(name = "用户邮箱")
    private String email;

    /** 手机号码 */
    @Excel(name = "手机号码")
    private String phonenumber;

    /** 用户性别 */
    @Excel(name = "用户性别", readConverterExp = "0=男,1=女,2=未知")
    private String sex;

    /** 用户头像 */
    private String avatar;

    /** 密码 */
    private String password;

    /** 帐号状态（0正常 1停用） */
    @Excel(name = "帐号状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** 删除标志（0代表存在 2代表删除） */
    private String delFlag;

    /** 最后登录IP */
    @Excel(name = "最后登录IP", type = Type.EXPORT)
    private String loginIp;

    /** 最后登录时间 */
    @Excel(name = "最后登录时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss", type = Type.EXPORT)
    private Date loginDate;

    /** 部门对象 */
    @Excels({
        @Excel(name = "部门名称", targetAttr = "deptName", type = Type.EXPORT),
        @Excel(name = "部门负责人", targetAttr = "leader", type = Type.EXPORT)
    })
    private SysDept dept;

    /** 角色对象 */
    private List<SysRole> roles;

    /** 角色组 */
    private Long[] roleIds;

    /** 岗位组（sys_post 岗位 ID，Long） */
    private Long[] postIds;

    /** 工作组ID（设备系统，对应 sb_work_group_user.group_id，String UUID） */
    private String[] workGroupIds;

    /** 角色ID */
    private Long roleId;

    /** 仓库组 */
    private Long[] warehouseIds;

    /** 科室组 */
    private Long[] departmentIds;

    /** 列表筛选：用户所属科室（sys_user_department.department_id） */
    private Long departmentId;

    /** 默认仓库（业务页下拉默认选中；与仓库权限 warehouseIds 无关） */
    private Long defaultWarehouseId;

    /** 默认科室（业务页下拉默认选中；与科室权限 departmentIds 无关） */
    private Long defaultDepartmentId;

    /**
     * 消息提醒权限 keys（逗号分隔）：warehouse=仓库预警, department=科室预警, data=数据异常预警
     */
    private String messageReminderKeys;

    /**
     * 登录后自动弹窗的消息提醒 keys（须为 messageReminderKeys 子集）
     */
    private String messageReminderPopupKeys;

    /**
     * 首页设置授权 keys（逗号分隔）：simple=默认，full=完整，purchase=采购，warehouse=库房，department=科室；空/未配置时前端默认显示「默认」首页
     */
    private String homePageKeys;

    /** 菜单组（平台为数字字符串，设备系统为 UUID 字符串） */
    private String[] menuIds;

    /** 岗位名称（用于列表显示） */
    private String postName;

    /** 用户默认仓库名称（列表/导出显示） */
    @Excel(name = "仓库", type = Type.EXPORT)
    private String warehouseName;

    /** 用户默认科室名称（列表/导出显示；无默认时回退主部门） */
    @Excel(name = "科室", type = Type.EXPORT)
    private String departmentNames;

    /** 工作组ID（设备系统，列表筛选：仅显示该工作组下的用户，对应 sb_work_group_user.group_id） */
    private String workgroupPostId;

    /** 耗材岗位/工作组ID（列表筛选：对应 sys_user_post.post_id） */
    private Long sysPostId;

    /** 仅列无耗材工作组用户：sys_user_post 无记录（列表筛选） */
    private Boolean withoutWorkgroup;

    /** 密码错误超限锁定（Redis，非帐号停用） */
    private Boolean pwdLocked;

    /** 密码锁定预计自动解锁时间 */
    private Date pwdUnlockTime;

    public SysUser()
    {

    }

    public SysUser(Long userId)
    {
        this.userId = userId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public boolean isAdmin()
    {
        return isAdmin(this.userId);
    }

    public static boolean isAdmin(Long userId)
    {
        return userId != null && 1L == userId;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public String getCustomerId()
    {
        return customerId;
    }

    public void setCustomerId(String customerId)
    {
        this.customerId = customerId;
    }

    public String getHisId()
    {
        return hisId;
    }

    public void setHisId(String hisId)
    {
        this.hisId = hisId;
    }

    @Xss(message = "用户昵称不能包含脚本字符")
    @Size(min = 0, max = 30, message = "用户昵称长度不能超过30个字符")
    public String getNickName()
    {
        return nickName;
    }

    public void setNickName(String nickName)
    {
        this.nickName = nickName;
    }

    public String getReferredName() {
        return referredName;
    }

    public void setReferredName(String referredName) {
        this.referredName = referredName;
    }

    @Xss(message = "用户账号不能包含脚本字符")
    @NotBlank(message = "用户账号不能为空")
    @Size(min = 0, max = 30, message = "用户账号长度不能超过30个字符")
    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    @Email(message = "邮箱格式不正确")
    @Size(min = 0, max = 50, message = "邮箱长度不能超过50个字符")
    public String getEmail()
    {
        return email;
    }

    public void setEmail(String email)
    {
        this.email = email;
    }

    @Size(min = 0, max = 11, message = "手机号码长度不能超过11个字符")
    public String getPhonenumber()
    {
        return phonenumber;
    }

    public void setPhonenumber(String phonenumber)
    {
        this.phonenumber = phonenumber;
    }

    public String getSex()
    {
        return sex;
    }

    public void setSex(String sex)
    {
        this.sex = sex;
    }

    public String getAvatar()
    {
        return avatar;
    }

    public void setAvatar(String avatar)
    {
        this.avatar = avatar;
    }

    public String getPassword()
    {
        return password;
    }

    public void setPassword(String password)
    {
        this.password = password;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public String getLoginIp()
    {
        return loginIp;
    }

    public void setLoginIp(String loginIp)
    {
        this.loginIp = loginIp;
    }

    public Date getLoginDate()
    {
        return loginDate;
    }

    public void setLoginDate(Date loginDate)
    {
        this.loginDate = loginDate;
    }

    public SysDept getDept()
    {
        return dept;
    }

    public void setDept(SysDept dept)
    {
        this.dept = dept;
    }

    public List<SysRole> getRoles()
    {
        return roles;
    }

    public void setRoles(List<SysRole> roles)
    {
        this.roles = roles;
    }

    public Long[] getRoleIds()
    {
        return roleIds;
    }

    public void setRoleIds(Long[] roleIds)
    {
        this.roleIds = roleIds;
    }

    public Long[] getPostIds()
    {
        return postIds;
    }

    public void setPostIds(Long[] postIds)
    {
        this.postIds = postIds;
    }

    public String[] getWorkGroupIds() {
        return workGroupIds;
    }

    public void setWorkGroupIds(String[] workGroupIds) {
        this.workGroupIds = workGroupIds;
    }

    public Long getRoleId()
    {
        return roleId;
    }

    public void setRoleId(Long roleId)
    {
        this.roleId = roleId;
    }

    public Long[] getWarehouseIds() {
        return warehouseIds;
    }

    public void setWarehouseIds(Long[] warehouseIds) {
        this.warehouseIds = warehouseIds;
    }

    public Long[] getDepartmentIds() {
        return departmentIds;
    }

    public void setDepartmentIds(Long[] departmentIds) {
        this.departmentIds = departmentIds;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public Long getDefaultWarehouseId() {
        return defaultWarehouseId;
    }

    public void setDefaultWarehouseId(Long defaultWarehouseId) {
        this.defaultWarehouseId = defaultWarehouseId;
    }

    public Long getDefaultDepartmentId() {
        return defaultDepartmentId;
    }

    public void setDefaultDepartmentId(Long defaultDepartmentId) {
        this.defaultDepartmentId = defaultDepartmentId;
    }

    public String getMessageReminderKeys() {
        return messageReminderKeys;
    }

    public void setMessageReminderKeys(String messageReminderKeys) {
        this.messageReminderKeys = messageReminderKeys;
    }

    public String getMessageReminderPopupKeys() {
        return messageReminderPopupKeys;
    }

    public void setMessageReminderPopupKeys(String messageReminderPopupKeys) {
        this.messageReminderPopupKeys = messageReminderPopupKeys;
    }

    public String getHomePageKeys() {
        return homePageKeys;
    }

    public void setHomePageKeys(String homePageKeys) {
        this.homePageKeys = homePageKeys;
    }

    public String[] getMenuIds() {
        return menuIds;
    }

    public void setMenuIds(String[] menuIds) {
        this.menuIds = menuIds;
    }

    public String getPostName() {
        return postName;
    }

    public void setPostName(String postName) {
        this.postName = postName;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public String getDepartmentNames() {
        if (departmentNames != null && !departmentNames.trim().isEmpty())
        {
            return departmentNames;
        }
        if (dept != null && dept.getDeptName() != null && !dept.getDeptName().trim().isEmpty())
        {
            return dept.getDeptName();
        }
        return departmentNames;
    }

    public void setDepartmentNames(String departmentNames) {
        this.departmentNames = departmentNames;
    }

    public String getWorkgroupPostId() {
        return workgroupPostId;
    }

    public void setWorkgroupPostId(String workgroupPostId) {
        this.workgroupPostId = workgroupPostId;
    }

    public Long getSysPostId() {
        return sysPostId;
    }

    public void setSysPostId(Long sysPostId) {
        this.sysPostId = sysPostId;
    }

    public Boolean getWithoutWorkgroup()
    {
        return withoutWorkgroup;
    }

    public void setWithoutWorkgroup(Boolean withoutWorkgroup)
    {
        this.withoutWorkgroup = withoutWorkgroup;
    }

    public Boolean getPwdLocked()
    {
        return pwdLocked;
    }

    public void setPwdLocked(Boolean pwdLocked)
    {
        this.pwdLocked = pwdLocked;
    }

    public Date getPwdUnlockTime()
    {
        return pwdUnlockTime;
    }

    public void setPwdUnlockTime(Date pwdUnlockTime)
    {
        this.pwdUnlockTime = pwdUnlockTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("userId", getUserId())
            .append("deptId", getDeptId())
            .append("hisId", getHisId())
            .append("userName", getUserName())
            .append("nickName", getNickName())
            .append("referredName", getReferredName())
            .append("email", getEmail())
            .append("phonenumber", getPhonenumber())
            .append("sex", getSex())
            .append("avatar", getAvatar())
            .append("password", getPassword())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("loginIp", getLoginIp())
            .append("loginDate", getLoginDate())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .append("warehouseName", getWarehouseName())
            .append("departmentNames", getDepartmentNames())
            .append("dept", getDept())
            .toString();
    }
}
