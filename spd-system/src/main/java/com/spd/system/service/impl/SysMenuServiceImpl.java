package com.spd.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.spd.common.constant.Constants;
import com.spd.common.constant.UserConstants;
import com.spd.common.core.domain.TreeSelect;
import com.spd.common.core.domain.entity.SysMenu;
import com.spd.common.core.domain.entity.SysRole;
import com.spd.common.core.domain.entity.SysUser;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.system.domain.SysPost;
import com.spd.system.domain.SysPostMenu;
import com.spd.system.domain.SysUserMenu;
import com.spd.system.domain.dto.MenuBatchGrantBody;
import com.spd.system.domain.hc.HcCustomerMenu;
import com.spd.system.domain.vo.MenuBatchGrantExistingVo;
import com.spd.system.domain.vo.MetaVo;
import com.spd.system.domain.vo.RouterVo;
import com.spd.system.mapper.HcCustomerMenuMapper;
import com.spd.system.mapper.SysMenuMapper;
import com.spd.system.mapper.SysPostMapper;
import com.spd.system.mapper.SysPostMenuMapper;
import com.spd.system.mapper.SysRoleMapper;
import com.spd.system.mapper.SysRoleMenuMapper;
import com.spd.system.mapper.SysUserMapper;
import com.spd.system.mapper.SysUserMenuMapper;
import com.spd.system.service.ISysMenuService;

/**
 * 菜单 业务层处理
 * 
 * @author spd
 */
@Service
public class SysMenuServiceImpl implements ISysMenuService
{
    public static final String PREMISSION_STRING = "perms[\"{0}\"]";

    @Autowired
    private SysMenuMapper menuMapper;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    @Autowired
    private HcCustomerMenuMapper hcCustomerMenuMapper;

    @Autowired
    private SysPostMapper postMapper;

    @Autowired
    private SysPostMenuMapper postMenuMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysUserMenuMapper userMenuMapper;

    /**
     * 根据用户查询系统菜单列表
     * 
     * @param userId 用户ID
     * @return 菜单列表
     */
    @Override
    public List<SysMenu> selectMenuList(Long userId)
    {
        return selectMenuList(new SysMenu(), userId);
    }

    /**
     * 查询系统菜单列表
     * 
     * @param menu 菜单信息
     * @return 菜单列表
     */
    @Override
    public List<SysMenu> selectMenuList(SysMenu menu, Long userId)
    {
        List<SysMenu> menuList = null;
        // 管理员显示所有菜单信息
        if (SysUser.isAdmin(userId))
        {
            menuList = menuMapper.selectMenuList(menu);
        }
        else
        {
            menu.getParams().put("userId", userId);
            menuList = menuMapper.selectMenuListByUserId(menu);
        }
        return menuList;
    }

    /**
     * 根据用户ID查询权限
     * 
     * @param userId 用户ID
     * @return 权限列表
     */
    @Override
    public Set<String> selectMenuPermsByUserId(Long userId, Boolean forTenant)
    {
        List<String> perms = menuMapper.selectMenuPermsByUserId(userId, forTenant);
        Set<String> permsSet = new HashSet<>();
        for (String perm : perms)
        {
            if (StringUtils.isNotEmpty(perm))
            {
                permsSet.addAll(Arrays.asList(perm.trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 根据角色ID查询权限
     * 
     * @param roleId 角色ID
     * @return 权限列表
     */
    @Override
    public Set<String> selectMenuPermsByRoleId(Long roleId)
    {
        List<String> perms = menuMapper.selectMenuPermsByRoleId(roleId);
        Set<String> permsSet = new HashSet<>();
        for (String perm : perms)
        {
            if (StringUtils.isNotEmpty(perm))
            {
                permsSet.addAll(Arrays.asList(perm.trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 根据用户ID查询菜单
     * 
     * @param userId 用户名称
     * @return 菜单列表
     */
    @Override
    public List<SysMenu> selectMenuTreeByUserId(Long userId, Boolean forTenant)
    {
        List<SysMenu> menus = null;
        if (SecurityUtils.isAdmin(userId))
        {
            menus = menuMapper.selectMenuTreeAll();
            // 仅放开数据中心下误标隐藏的报表目录，避免把设备维修/保养等故意隐藏的一级目录整批拉回侧栏
            unhideSpecificMenus(menus, 1500L, 1501L);
        }
        else
        {
            menus = menuMapper.selectMenuTreeByUserId(userId, forTenant);
            // 租户：sys_user_menu 仅含叶子时，若祖先目录在「扩展写库」时被 is_platform 误判中断，getRouters 无法从 parent_id=0 组树，侧栏不显示子菜单
            if (menus != null && !menus.isEmpty() && Boolean.TRUE.equals(forTenant))
            {
                menus = appendMissingAncestorMenusForHcRouter(menus);
                normalizeVisibleForHcSidebar(menus);
            }
        }
        return getChildPerms(menus, 0);
    }

    /** 仅将指定 menu_id 的可见性改为显示（不改库，仅本次路由树） */
    private void unhideSpecificMenus(List<SysMenu> menus, Long... menuIds)
    {
        if (menus == null || menuIds == null || menuIds.length == 0)
        {
            return;
        }
        java.util.Set<Long> idSet = new java.util.HashSet<>();
        for (Long id : menuIds)
        {
            if (id != null)
            {
                idSet.add(id);
            }
        }
        for (SysMenu m : menus)
        {
            if (m != null && m.getMenuId() != null && idSet.contains(m.getMenuId()))
            {
                m.setVisible("0");
            }
        }
    }

    /**
     * 侧栏可见性校正：路由 hidden 来自 menu.visible；若目录(M)被标为「隐藏」，其下子路由整枝不渲染。
     * 耗材科室下页面(C) component 以 department/ 开头时同理。仅修正本次返回的内存对象。
     */
    private void normalizeVisibleForHcSidebar(List<SysMenu> menus)
    {
        if (menus == null)
        {
            return;
        }
        for (SysMenu m : menus)
        {
            if (m == null)
            {
                continue;
            }
            if (!"1".equals(String.valueOf(m.getVisible()).trim()))
            {
                continue;
            }
            if (UserConstants.TYPE_DIR.equals(m.getMenuType()))
            {
                m.setVisible("0");
                continue;
            }
            if (UserConstants.TYPE_MENU.equals(m.getMenuType())
                    && StringUtils.isNotEmpty(m.getComponent())
                    && m.getComponent().startsWith("department/"))
            {
                m.setVisible("0");
            }
        }
    }

    /**
     * 耗材租户侧栏：沿 parent_id 向上只读补充缺失的祖先菜单行（仅用于组树，不改变 sys_user_menu 落库）。
     * 若某级目录(M)被误标 is_platform=1，expandMenuIdsWithAncestorsForTenant 会中断导致无祖先 ID，此处仍补充 M 目录以便挂载子菜单。
     */
    private List<SysMenu> appendMissingAncestorMenusForHcRouter(List<SysMenu> menus)
    {
        Map<Long, SysMenu> byId = new LinkedHashMap<>();
        for (SysMenu m : menus)
        {
            if (m != null && m.getMenuId() != null)
            {
                byId.put(m.getMenuId(), m);
            }
        }
        boolean added = true;
        while (added)
        {
            added = false;
            for (Long id : new ArrayList<>(byId.keySet()))
            {
                SysMenu node = byId.get(id);
                if (node == null)
                {
                    continue;
                }
                Long pid = node.getParentId();
                if (pid == null || pid <= 0 || byId.containsKey(pid))
                {
                    continue;
                }
                SysMenu parent = menuMapper.selectMenuById(pid);
                if (parent == null || !"0".equals(String.valueOf(parent.getStatus()).trim()))
                {
                    continue;
                }
                if ("1".equals(String.valueOf(parent.getIsPlatform()).trim())
                        && !UserConstants.TYPE_DIR.equals(parent.getMenuType()))
                {
                    continue;
                }
                byId.put(pid, parent);
                added = true;
            }
        }
        return new ArrayList<>(byId.values());
    }

    /**
     * 根据角色ID查询菜单树信息
     * 
     * @param roleId 角色ID
     * @return 选中菜单列表
     */
    @Override
    public List<Long> selectMenuListByRoleId(Long roleId)
    {
        SysRole role = roleMapper.selectRoleById(roleId);
        return menuMapper.selectMenuListByRoleId(roleId, role.isMenuCheckStrictly());
    }

    /**
     * 构建前端路由所需要的菜单
     * 
     * @param menus 菜单列表
     * @return 路由列表
     */
    @Override
    public List<RouterVo> buildMenus(List<SysMenu> menus)
    {
        return buildMenus(menus, null);
    }

    @Override
    public List<RouterVo> buildMenus(List<SysMenu> menus, java.util.Set<Long> pausedMenuIds)
    {
        boolean markPaused = pausedMenuIds != null && !pausedMenuIds.isEmpty();
        List<RouterVo> routers = new LinkedList<RouterVo>();
        for (SysMenu menu : menus)
        {
            boolean paused = markPaused && pausedMenuIds.contains(menu.getMenuId());
            RouterVo router = new RouterVo();
            router.setHidden("1".equals(menu.getVisible()));
            router.setName(getRouteName(menu));
            router.setPath(getRouterPath(menu));
            router.setComponent(getComponent(menu));
            router.setQuery(menu.getQuery());
            MetaVo meta = new MetaVo(menu.getMenuName(), menu.getIcon(), StringUtils.equals("1", menu.getIsCache()), menu.getPath());
            if (markPaused) {
                meta.setPaused(paused);
            }
            router.setMeta(meta);
            List<SysMenu> cMenus = menu.getChildren();
            if (StringUtils.isNotEmpty(cMenus) && UserConstants.TYPE_DIR.equals(menu.getMenuType()))
            {
                router.setAlwaysShow(true);
                router.setRedirect("noRedirect");
                router.setChildren(buildMenus(cMenus, markPaused ? pausedMenuIds : null));
            }
            else if (isMenuFrame(menu))
            {
                router.setMeta(null);
                List<RouterVo> childrenList = new ArrayList<RouterVo>();
                RouterVo children = new RouterVo();
                children.setPath(menu.getPath());
                children.setComponent(menu.getComponent());
                children.setName(StringUtils.capitalize(menu.getPath()));
                MetaVo childMeta = new MetaVo(menu.getMenuName(), menu.getIcon(), StringUtils.equals("1", menu.getIsCache()), menu.getPath());
                if (markPaused) {
                    childMeta.setPaused(paused);
                }
                children.setMeta(childMeta);
                children.setQuery(menu.getQuery());
                childrenList.add(children);
                router.setChildren(childrenList);
            }
            else if (menu.getParentId().intValue() == 0 && isInnerLink(menu))
            {
                MetaVo innerMeta = new MetaVo(menu.getMenuName(), menu.getIcon());
                if (markPaused) {
                    innerMeta.setPaused(paused);
                }
                router.setMeta(innerMeta);
                router.setPath("/");
                List<RouterVo> childrenList = new ArrayList<RouterVo>();
                RouterVo children = new RouterVo();
                String routerPath = innerLinkReplaceEach(menu.getPath());
                children.setPath(routerPath);
                children.setComponent(UserConstants.INNER_LINK);
                children.setName(StringUtils.capitalize(routerPath));
                MetaVo innerChildMeta = new MetaVo(menu.getMenuName(), menu.getIcon(), menu.getPath());
                if (markPaused) {
                    innerChildMeta.setPaused(paused);
                }
                children.setMeta(innerChildMeta);
                childrenList.add(children);
                router.setChildren(childrenList);
            }
            routers.add(router);
        }
        return routers;
    }

    /**
     * 构建前端所需要树结构
     * 
     * @param menus 菜单列表
     * @return 树结构列表
     */
    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> menus)
    {
        List<SysMenu> returnList = new ArrayList<SysMenu>();
        List<Long> tempList = menus.stream().map(SysMenu::getMenuId).collect(Collectors.toList());
        for (Iterator<SysMenu> iterator = menus.iterator(); iterator.hasNext();)
        {
            SysMenu menu = (SysMenu) iterator.next();
            // 如果是顶级节点, 遍历该父节点的所有子节点
            if (!tempList.contains(menu.getParentId()))
            {
                recursionFn(menus, menu);
                returnList.add(menu);
            }
        }
        if (returnList.isEmpty())
        {
            returnList = menus;
        }
        return returnList;
    }

    /**
     * 构建前端所需要下拉树结构
     * 
     * @param menus 菜单列表
     * @return 下拉树结构列表
     */
    @Override
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus)
    {
        List<SysMenu> menuTrees = buildMenuTree(menus);
        return menuTrees.stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    /**
     * 根据菜单ID查询信息
     * 
     * @param menuId 菜单ID
     * @return 菜单信息
     */
    @Override
    public SysMenu selectMenuById(Long menuId)
    {
        return menuMapper.selectMenuById(menuId);
    }

    /**
     * 是否存在菜单子节点
     * 
     * @param menuId 菜单ID
     * @return 结果
     */
    @Override
    public boolean hasChildByMenuId(Long menuId)
    {
        int result = menuMapper.hasChildByMenuId(menuId);
        return result > 0;
    }

    /**
     * 查询菜单使用数量
     * 
     * @param menuId 菜单ID
     * @return 结果
     */
    @Override
    public boolean checkMenuExistRole(Long menuId)
    {
        int result = roleMenuMapper.checkMenuExistRole(menuId);
        return result > 0;
    }

    /**
     * 新增保存菜单信息
     * 
     * @param menu 菜单信息
     * @return 结果
     */
    @Override
    public int insertMenu(SysMenu menu)
    {
        sanitizeHcMenuFlags(menu);
        return menuMapper.insertMenu(menu);
    }

    /**
     * 修改保存菜单信息
     * 
     * @param menu 菜单信息
     * @return 结果
     */
    @Override
    public int updateMenu(SysMenu menu)
    {
        sanitizeHcMenuFlags(menu);
        return menuMapper.updateMenu(menu);
    }

    /**
     * 耗材菜单扩展字段：仅允许 0/1；平台独占菜单不可「默认对客户开放」（与功能重置 SQL 一致）。
     */
    private void sanitizeHcMenuFlags(SysMenu menu)
    {
        if (menu == null)
        {
            return;
        }
        String ip = StringUtils.trimToEmpty(menu.getIsPlatform());
        if (!"1".equals(ip))
        {
            ip = "0";
        }
        menu.setIsPlatform(ip);
        String open = StringUtils.trimToEmpty(menu.getDefaultOpenToCustomer());
        if (!"1".equals(open))
        {
            open = "0";
        }
        if ("1".equals(ip))
        {
            open = "0";
        }
        menu.setDefaultOpenToCustomer(open);
    }

    /**
     * 删除菜单管理信息
     * 
     * @param menuId 菜单ID
     * @return 结果
     */
    @Override
    public int deleteMenuById(Long menuId)
    {
        return menuMapper.deleteMenuById(menuId);
    }

    /**
     * 校验菜单名称是否唯一
     * 
     * @param menu 菜单信息
     * @return 结果
     */
    @Override
    public boolean checkMenuNameUnique(SysMenu menu)
    {
        // 修改时排除自身；同父级下多条同名时 limit 1 可能取到本行以外的记录，必须在 SQL 中排除 menu_id
        Long excludeId = (menu.getMenuId() != null && menu.getMenuId() > 0L) ? menu.getMenuId() : null;
        SysMenu info = menuMapper.checkMenuNameUnique(menu.getMenuName(), menu.getParentId(), excludeId,
            menu.getMenuType());
        return StringUtils.isNull(info) ? UserConstants.UNIQUE : UserConstants.NOT_UNIQUE;
    }

    @Override
    public List<TreeSelect> selectMenuTreeForHcCustomerAssign()
    {
        List<SysMenu> menus = menuMapper.selectMenuTreeForHcCustomerAssign();
        if (menus == null)
        {
            menus = new ArrayList<>();
        }
        // 归拢错挂节点：订单审查→订单管理；过滤已删除装备字典/gzShipment；再纠偏数字名并补祖先
        menus = normalizeAssignMenuHierarchy(menus);
        sanitizeBrokenMenuNamesForAssign(menus);
        menus = appendAncestorMenusForHcAssignTree(menus);
        sanitizeBrokenMenuNamesForAssign(menus);
        return buildMenuTreeSelect(menus);
    }

    /**
     * 授权树父子归拢（仅影响本次树展示/勾选结构，不写库）：
     * - 订单审查挂到「订单管理」
     * - 过滤已废弃 gzShipment、已删除「装备字典」
     */
    private List<SysMenu> normalizeAssignMenuHierarchy(List<SysMenu> menus)
    {
        Map<Long, SysMenu> byId = new LinkedHashMap<>();
        if (menus != null)
        {
            for (SysMenu m : menus)
            {
                if (m != null && m.getMenuId() != null)
                {
                    byId.put(m.getMenuId(), m);
                }
            }
        }

        Long orderMgmtId = findMenuIdInMap(byId, 3947L, "orderMgmt", "订单管理", UserConstants.TYPE_DIR);
        if (orderMgmtId == null)
        {
            orderMgmtId = loadAndPutMenu(byId, 3947L);
        }

        // 摘掉废弃菜单：gzShipment 脏数据、装备字典整枝
        byId.entrySet().removeIf(e -> isRetiredGzShipmentJunk(e.getValue()) || isRetiredEquipmentDict(e.getValue()));

        for (SysMenu m : byId.values())
        {
            if (m == null)
            {
                continue;
            }
            String component = StringUtils.trimToEmpty(m.getComponent());

            if (orderMgmtId != null
                && (Long.valueOf(3196L).equals(m.getMenuId())
                    || "caigou/shenhe/index".equals(component)
                    || "caigou/publish/index".equals(component)))
            {
                m.setParentId(orderMgmtId);
            }
        }

        List<SysMenu> out = new ArrayList<>(byId.values());
        out.sort(Comparator
            .comparing((SysMenu x) -> x.getParentId() != null ? x.getParentId() : 0L)
            .thenComparing(x -> x.getOrderNum() != null ? x.getOrderNum() : 0));
        return out;
    }

    /** 历史脏数据：menu_1193/stockApply 等，对应已废弃 gzShipment 页面 */
    private boolean isRetiredGzShipmentJunk(SysMenu menu)
    {
        if (menu == null || menu.getMenuId() == null)
        {
            return false;
        }
        long id = menu.getMenuId();
        if (id == 1193L || id == 1199L || id == 1200L || id == 1201L || id == 1202L)
        {
            return true;
        }
        String component = StringUtils.trimToEmpty(menu.getComponent());
        return component.startsWith("gzShipment/");
    }

    /** 公共已删除：装备字典页面及按钮，授权树不再展示 */
    private boolean isRetiredEquipmentDict(SysMenu menu)
    {
        if (menu == null)
        {
            return false;
        }
        Long id = menu.getMenuId();
        if (id != null && (id == 1347L || id == 3436L || id == 3437L || id == 3438L
            || id == 3439L || id == 3440L || id == 3441L))
        {
            return true;
        }
        String component = StringUtils.trimToEmpty(menu.getComponent());
        if ("foundation/equipmentDict/index".equals(component))
        {
            return true;
        }
        String perms = StringUtils.trimToEmpty(menu.getPerms());
        if (perms.startsWith("foundation:equipmentDict:"))
        {
            return true;
        }
        String name = StringUtils.trimToEmpty(menu.getMenuName());
        return name.contains("装备字典");
    }

    private Long findMenuIdInMap(Map<Long, SysMenu> byId, Long preferredId, String path, String name, String menuType)
    {
        if (preferredId != null && byId.containsKey(preferredId))
        {
            return preferredId;
        }
        for (SysMenu m : byId.values())
        {
            if (m == null || m.getMenuId() == null)
            {
                continue;
            }
            if (StringUtils.isNotEmpty(menuType)
                && !menuType.equals(StringUtils.trimToEmpty(m.getMenuType())))
            {
                continue;
            }
            if (StringUtils.isNotEmpty(path) && path.equals(StringUtils.trimToEmpty(m.getPath())))
            {
                return m.getMenuId();
            }
            if (StringUtils.isNotEmpty(name) && name.equals(StringUtils.trimToEmpty(m.getMenuName())))
            {
                return m.getMenuId();
            }
        }
        return null;
    }

    private Long loadAndPutMenu(Map<Long, SysMenu> byId, Long menuId)
    {
        if (menuId == null || menuId <= 0L)
        {
            return null;
        }
        if (byId.containsKey(menuId))
        {
            return menuId;
        }
        SysMenu loaded = menuMapper.selectMenuById(menuId);
        if (loaded == null || loaded.getMenuId() == null)
        {
            return null;
        }
        // 停用/平台菜单仍可作目录挂载点，避免按钮掉成根节点
        byId.put(loaded.getMenuId(), loaded);
        return loaded.getMenuId();
    }

    /**
     * 授权树展示名纠偏：menu_name 为空或纯数字时，按 component/perms/remark/menuId 回填可读名称。
     */
    private void sanitizeBrokenMenuNamesForAssign(List<SysMenu> menus)
    {
        if (menus == null || menus.isEmpty())
        {
            return;
        }
        for (SysMenu menu : menus)
        {
            if (menu == null)
            {
                continue;
            }
            String name = StringUtils.trimToEmpty(menu.getMenuName());
            if (!name.isEmpty() && !name.matches("^\\d+$"))
            {
                continue;
            }
            String fixed = resolveFallbackMenuName(menu);
            if (StringUtils.isNotEmpty(fixed))
            {
                menu.setMenuName(fixed);
            }
        }
    }

    private String resolveFallbackMenuName(SysMenu menu)
    {
        if (menu == null)
        {
            return null;
        }
        String byComponent = FALLBACK_MENU_NAME_BY_COMPONENT.get(StringUtils.trimToEmpty(menu.getComponent()));
        if (StringUtils.isNotEmpty(byComponent))
        {
            return byComponent;
        }
        String byPerms = FALLBACK_MENU_NAME_BY_PERMS.get(StringUtils.trimToEmpty(menu.getPerms()));
        if (StringUtils.isNotEmpty(byPerms))
        {
            return byPerms;
        }
        String byId = FALLBACK_MENU_NAME_BY_ID.get(menu.getMenuId());
        if (StringUtils.isNotEmpty(byId))
        {
            return byId;
        }
        String remark = StringUtils.trimToEmpty(menu.getRemark());
        if (!remark.isEmpty() && !remark.matches("^\\d+$") && !isTechMenuToken(remark))
        {
            return remark;
        }
        String path = StringUtils.trimToEmpty(menu.getPath());
        // path 常被写成 menu_1193 / stockApply 等技术串，不能当中文名展示
        if (!path.isEmpty() && !"#".equals(path) && !path.matches("^\\d+$") && !isTechMenuToken(path))
        {
            return path;
        }
        if (menu.getMenuId() != null)
        {
            return "未命名菜单(" + menu.getMenuId() + ")";
        }
        return null;
    }

    /** menu_1193、stockApply、camelCase/纯英文数字路径等技术标识，不宜直接当菜单名 */
    private boolean isTechMenuToken(String token)
    {
        if (StringUtils.isEmpty(token))
        {
            return true;
        }
        String t = token.trim();
        if (t.matches("(?i)^menu[_-]?\\d+$"))
        {
            return true;
        }
        if (t.matches("^[A-Za-z][A-Za-z0-9_/.-]*$") && !t.contains(" "))
        {
            return true;
        }
        return false;
    }

    private static final Map<Long, String> FALLBACK_MENU_NAME_BY_ID = new HashMap<>();
    private static final Map<String, String> FALLBACK_MENU_NAME_BY_COMPONENT = new HashMap<>();
    private static final Map<String, String> FALLBACK_MENU_NAME_BY_PERMS = new HashMap<>();

    static
    {
        FALLBACK_MENU_NAME_BY_ID.put(3431L, "68分类维护");
        FALLBACK_MENU_NAME_BY_ID.put(3442L, "物资分类");
        FALLBACK_MENU_NAME_BY_ID.put(3447L, "仓库维护");
        FALLBACK_MENU_NAME_BY_ID.put(3432L, "68分类新增");
        FALLBACK_MENU_NAME_BY_ID.put(3433L, "68分类修改");
        FALLBACK_MENU_NAME_BY_ID.put(3434L, "68分类导出");
        FALLBACK_MENU_NAME_BY_ID.put(3435L, "68分类删除");

        FALLBACK_MENU_NAME_BY_COMPONENT.put("foundation/category68/index", "68分类维护");
        FALLBACK_MENU_NAME_BY_COMPONENT.put("foundation/materialCategory/index", "物资分类");
        FALLBACK_MENU_NAME_BY_COMPONENT.put("foundation/warehouse/index", "仓库维护");

        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:category68:list", "68分类维护");
        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:category68:add", "68分类新增");
        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:category68:edit", "68分类修改");
        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:category68:export", "68分类导出");
        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:category68:remove", "68分类删除");
        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:materialCategory:list", "物资分类");
        FALLBACK_MENU_NAME_BY_PERMS.put("foundation:warehouse:list", "仓库维护");
    }

    @Override
    public List<TreeSelect> selectMenuTreeForPostAssign(String tenantId)
    {
        if (StringUtils.isEmpty(tenantId)) {
            return new ArrayList<>();
        }
        List<SysMenu> customerMenus = menuMapper.selectMenuTreeForPostAssign(tenantId);
        Set<Long> customerGrantedIds = new HashSet<>();
        if (customerMenus != null)
        {
            for (SysMenu m : customerMenus)
            {
                if (m != null && m.getMenuId() != null)
                {
                    customerGrantedIds.add(m.getMenuId());
                }
            }
        }
        List<SysMenu> menus = customerMenus != null ? new ArrayList<>(customerMenus) : new ArrayList<>();
        // 仅向上补齐目录节点用于建树，不向下展开租户未在 hc_customer_menu 登记的子功能，避免授权树出现客户未开通的菜单
        menus = appendAncestorMenusForHcAssignTree(menus);
        List<TreeSelect> tree = buildMenuTreeSelect(menus);
        return pruneAssignTreeForCustomerScope(tree, customerGrantedIds);
    }

    @Override
    public boolean isMenuUnderCustomerHcScope(String tenantId, Long menuId)
    {
        if (StringUtils.isEmpty(tenantId) || menuId == null || menuId <= 0)
        {
            return false;
        }
        List<Long> grantedList = hcCustomerMenuMapper.selectMenuIdsByTenantId(tenantId);
        Set<Long> customerGranted = grantedList != null ? new HashSet<>(grantedList) : new HashSet<>();
        return isMenuIdUnderCustomerGrantedScope(menuId, customerGranted, loadActiveMenuMap());
    }

    @Override
    public void validateMenusUnderCustomerHcScope(String tenantId, List<Long> menuIds)
    {
        if (StringUtils.isEmpty(tenantId) || menuIds == null || menuIds.isEmpty())
        {
            return;
        }
        List<Long> grantedList = hcCustomerMenuMapper.selectMenuIdsByTenantId(tenantId);
        Set<Long> customerGranted = grantedList != null ? new HashSet<>(grantedList) : new HashSet<>();
        Map<Long, SysMenu> menuMap = loadActiveMenuMap();
        for (Long menuId : menuIds)
        {
            if (menuId == null || menuId <= 0)
            {
                continue;
            }
            if (!isMenuIdUnderCustomerGrantedScope(menuId, customerGranted, menuMap))
            {
                throw new ServiceException("菜单权限必须在客户菜单权限范围内，请从客户已分配菜单中选择");
            }
        }
    }

    @Override
    public List<Long> filterMenuIdsUnderCustomerHcScope(String tenantId, List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return new ArrayList<>();
        }
        if (StringUtils.isEmpty(tenantId))
        {
            return new ArrayList<>(menuIds);
        }
        Set<Long> customerGranted = new HashSet<>(hcCustomerMenuMapper.selectMenuIdsByTenantId(tenantId));
        if (customerGranted.isEmpty())
        {
            return new ArrayList<>();
        }
        Map<Long, SysMenu> menuMap = loadActiveMenuMap();
        List<Long> out = new ArrayList<>();
        for (Long id : menuIds)
        {
            if (id == null || id <= 0)
            {
                continue;
            }
            if (!isMenuIdUnderCustomerGrantedScope(id, customerGranted, menuMap))
            {
                continue;
            }
            SysMenu menu = menuMap.get(id);
            if (menu != null && "1".equals(StringUtils.trimToEmpty(menu.getIsPlatform())))
            {
                continue;
            }
            out.add(id);
        }
        return out;
    }

    /** 一次加载启用菜单的 id/parent/is_platform，供授权过滤在内存中走祖先链 */
    private Map<Long, SysMenu> loadActiveMenuMap()
    {
        SysMenu query = new SysMenu();
        query.setStatus("0");
        List<SysMenu> list = menuMapper.selectMenuList(query);
        Map<Long, SysMenu> map = new HashMap<>();
        if (list != null)
        {
            for (SysMenu m : list)
            {
                if (m != null && m.getMenuId() != null)
                {
                    map.put(m.getMenuId(), m);
                }
            }
        }
        return map;
    }

    private boolean isMenuIdUnderCustomerGrantedScope(Long menuId, Set<Long> customerGranted, Map<Long, SysMenu> menuMap)
    {
        Long cur = menuId;
        int guard = 0;
        while (cur != null && cur > 0 && guard++ < 200)
        {
            if (customerGranted.contains(cur))
            {
                return true;
            }
            SysMenu m = menuMap.get(cur);
            if (m == null || m.getParentId() == null)
            {
                break;
            }
            cur = m.getParentId();
        }
        return false;
    }

    /**
     * 用户/工作组菜单授权树：客户未开通且无下级的节点不展示；有下级则仅作目录展示且不可勾选。
     */
    private List<TreeSelect> pruneAssignTreeForCustomerScope(List<TreeSelect> nodes, Set<Long> customerGrantedIds)
    {
        if (nodes == null || nodes.isEmpty())
        {
            return new ArrayList<>();
        }
        List<TreeSelect> result = new ArrayList<>();
        for (TreeSelect node : nodes)
        {
            TreeSelect pruned = pruneAssignTreeNodeForCustomerScope(node, customerGrantedIds);
            if (pruned != null)
            {
                result.add(pruned);
            }
        }
        return result;
    }

    private TreeSelect pruneAssignTreeNodeForCustomerScope(TreeSelect node, Set<Long> customerGrantedIds)
    {
        if (node == null || node.getId() == null)
        {
            return null;
        }
        List<TreeSelect> prunedChildren = new ArrayList<>();
        if (node.getChildren() != null)
        {
            for (TreeSelect child : node.getChildren())
            {
                TreeSelect pc = pruneAssignTreeNodeForCustomerScope(child, customerGrantedIds);
                if (pc != null)
                {
                    prunedChildren.add(pc);
                }
            }
        }
        boolean granted = customerGrantedIds != null && customerGrantedIds.contains(node.getId());
        if (granted)
        {
            node.setChildren(prunedChildren.isEmpty() ? null : prunedChildren);
            node.setCheckable(Boolean.TRUE);
            return node;
        }
        if (prunedChildren.isEmpty())
        {
            return null;
        }
        node.setChildren(prunedChildren);
        node.setCheckable(Boolean.FALSE);
        return node;
    }

    @Override
    public List<Long> expandMenuIdsWithAncestorsForTenant(List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return new ArrayList<>();
        }
        Map<Long, SysMenu> menuMap = loadActiveMenuMap();
        Set<Long> have = new LinkedHashSet<>();
        for (Long id : menuIds)
        {
            if (id == null || id <= 0)
            {
                continue;
            }
            Long cur = id;
            while (cur != null && cur > 0)
            {
                if (!have.add(cur))
                {
                    break;
                }
                SysMenu m = menuMap.get(cur);
                if (m == null)
                {
                    break;
                }
                Long pid = m.getParentId();
                if (pid == null || pid <= 0)
                {
                    break;
                }
                SysMenu parent = menuMap.get(pid);
                // 目录(M)被误标 is_platform=1 时仍须纳入祖先链，否则租户 sys_user_menu 无父级 ID，getRouters 无法组树
                if (parent != null && "1".equals(String.valueOf(parent.getIsPlatform()).trim())
                        && !UserConstants.TYPE_DIR.equals(parent.getMenuType()))
                {
                    break;
                }
                cur = pid;
            }
        }
        return new ArrayList<>(have);
    }

    @Override
    public List<Long> expandMenuIdsWithDescendants(List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return new ArrayList<>();
        }
        Set<Long> have = new LinkedHashSet<>();
        for (Long id : menuIds)
        {
            if (id != null && id > 0)
            {
                have.add(id);
            }
        }
        List<Long> frontier = new ArrayList<>(have);
        while (!frontier.isEmpty())
        {
            // 大 IN 列表分批，避免单次 SQL 过长
            List<SysMenu> children = new ArrayList<>();
            for (int from = 0; from < frontier.size(); from += 400)
            {
                int to = Math.min(from + 400, frontier.size());
                List<SysMenu> part = menuMapper.selectMenuListChildrenOfParents(frontier.subList(from, to));
                if (part != null && !part.isEmpty())
                {
                    children.addAll(part);
                }
            }
            frontier = new ArrayList<>();
            for (SysMenu ch : children)
            {
                if (ch == null || ch.getMenuId() == null)
                {
                    continue;
                }
                if (have.add(ch.getMenuId()))
                {
                    frontier.add(ch.getMenuId());
                }
            }
        }
        return new ArrayList<>(have);
    }

    @Override
    public void assertMenusAssignableToCustomer(List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (Long id : menuIds)
        {
            if (id != null && id > 0)
            {
                ids.add(id);
            }
        }
        for (int from = 0; from < ids.size(); from += 400)
        {
            int to = Math.min(from + 400, ids.size());
            List<SysMenu> menus = menuMapper.selectMenuByIds(ids.subList(from, to));
            if (menus == null)
            {
                continue;
            }
            for (SysMenu menu : menus)
            {
                if (menu != null && "1".equals(menu.getIsPlatform()))
                {
                    throw new ServiceException("不能将平台管理菜单分配给客户，请从可分配菜单中选择");
                }
            }
        }
    }

    /**
     * 向下补齐：任意 hc_customer_menu 中存在的节点，其下所有非平台 M/C/F 子孙均纳入授权树
     */
    private List<SysMenu> appendDescendantMenusForHcAssignTree(List<SysMenu> menus)
    {
        if (menus == null || menus.isEmpty())
        {
            return menus;
        }
        Map<Long, SysMenu> byId = new LinkedHashMap<>();
        for (SysMenu m : menus)
        {
            if (m != null && m.getMenuId() != null)
            {
                byId.put(m.getMenuId(), m);
            }
        }
        List<Long> frontier = new ArrayList<>(byId.keySet());
        while (!frontier.isEmpty())
        {
            List<SysMenu> children = menuMapper.selectMenuListChildrenOfParents(frontier);
            frontier = new ArrayList<>();
            if (children == null)
            {
                break;
            }
            for (SysMenu ch : children)
            {
                if (ch == null || ch.getMenuId() == null)
                {
                    continue;
                }
                if (!byId.containsKey(ch.getMenuId()))
                {
                    byId.put(ch.getMenuId(), ch);
                    frontier.add(ch.getMenuId());
                }
            }
        }
        List<SysMenu> merged = new ArrayList<>(byId.values());
        merged.sort(Comparator
            .comparing((SysMenu x) -> x.getParentId() != null ? x.getParentId() : 0L)
            .thenComparing(x -> x.getOrderNum() != null ? x.getOrderNum() : 0));
        return merged;
    }

    /**
     * 客户可分配菜单可能未包含目录(M)节点，仅含子菜单/按钮时无法建树；向上补齐 sys_menu 中的父级（至根），便于「全功能展示、按需勾选」。
     */
    private List<SysMenu> appendAncestorMenusForHcAssignTree(List<SysMenu> menus)
    {
        if (menus == null || menus.isEmpty())
        {
            return menus;
        }
        Map<Long, SysMenu> byId = new LinkedHashMap<>();
        for (SysMenu m : menus)
        {
            if (m != null && m.getMenuId() != null)
            {
                byId.put(m.getMenuId(), m);
            }
        }
        int guard = 0;
        while (guard++ < 64)
        {
            Set<Long> missingPids = new HashSet<>();
            for (SysMenu m : byId.values())
            {
                if (m == null)
                {
                    continue;
                }
                Long pid = m.getParentId();
                if (pid != null && pid > 0 && !byId.containsKey(pid))
                {
                    missingPids.add(pid);
                }
            }
            if (missingPids.isEmpty())
            {
                break;
            }
            List<SysMenu> parents = menuMapper.selectMenuByIds(new ArrayList<>(missingPids));
            if (parents == null || parents.isEmpty())
            {
                break;
            }
            int added = 0;
            for (SysMenu parent : parents)
            {
                if (parent == null || parent.getMenuId() == null)
                {
                    continue;
                }
                // 与 expandMenuIdsWithAncestorsForTenant 一致：目录(M) 即 is_platform=1 亦须纳入，否则子节点 parent 永远缺失导致死循环查库
                boolean platformNonDir = "1".equals(StringUtils.trimToEmpty(parent.getIsPlatform()))
                        && !UserConstants.TYPE_DIR.equals(StringUtils.trimToEmpty(parent.getMenuType()));
                if (platformNonDir)
                {
                    continue;
                }
                if (!byId.containsKey(parent.getMenuId()))
                {
                    byId.put(parent.getMenuId(), parent);
                    added++;
                }
            }
            if (added == 0)
            {
                break;
            }
        }
        List<SysMenu> merged = new ArrayList<>(byId.values());
        merged.sort(Comparator
            .comparing((SysMenu x) -> x.getParentId() != null ? x.getParentId() : 0L)
            .thenComparing(x -> x.getOrderNum() != null ? x.getOrderNum() : 0));
        return merged;
    }

    @Override
    public List<SysMenu> selectMenuTreeForDefaultOpenBatch()
    {
        List<SysMenu> menus = menuMapper.selectMenuTreeAll();
        if (menus == null)
        {
            return new ArrayList<>();
        }
        return getChildPerms(menus, 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSetDefaultOpenToCustomer(List<Long> menuIds)
    {
        String updateBy = SecurityUtils.getUserIdStr();
        menuMapper.resetAllDefaultOpenToCustomer(updateBy);
        if (menuIds != null && !menuIds.isEmpty())
        {
            menuMapper.batchSetDefaultOpenToCustomer(menuIds, updateBy);
        }
    }

    @Override
    public void markMenusDefaultOpenToCustomer(List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return;
        }
        menuMapper.batchSetDefaultOpenToCustomer(menuIds, SecurityUtils.getUserIdStr());
    }

    /**
     * 获取路由名称
     * 
     * @param menu 菜单信息
     * @return 路由名称
     */
    public String getRouteName(SysMenu menu)
    {
        String routerName = StringUtils.capitalize(menu.getPath());
        // 非外链并且是一级目录（类型为目录）
        if (isMenuFrame(menu))
        {
            routerName = StringUtils.EMPTY;
        }
        return routerName;
    }

    /**
     * 获取路由地址
     * 
     * @param menu 菜单信息
     * @return 路由地址
     */
    public String getRouterPath(SysMenu menu)
    {
        String routerPath = menu.getPath();
        // 内链打开外网方式
        if (menu.getParentId().intValue() != 0 && isInnerLink(menu))
        {
            routerPath = innerLinkReplaceEach(routerPath);
        }
        // 非外链并且是一级目录（类型为目录）
        if (0 == menu.getParentId().intValue() && UserConstants.TYPE_DIR.equals(menu.getMenuType())
                && UserConstants.NO_FRAME.equals(menu.getIsFrame()))
        {
            routerPath = "/" + menu.getPath();
        }
        // 非外链并且是一级目录（类型为菜单）
        else if (isMenuFrame(menu))
        {
            routerPath = "/";
        }
        return routerPath;
    }

    /**
     * 获取组件信息
     * 
     * @param menu 菜单信息
     * @return 组件信息
     */
    public String getComponent(SysMenu menu)
    {
        String component = UserConstants.LAYOUT;
        if (StringUtils.isNotEmpty(menu.getComponent()) && !isMenuFrame(menu))
        {
            component = menu.getComponent();
        }
        else if (StringUtils.isEmpty(menu.getComponent()) && menu.getParentId().intValue() != 0 && isInnerLink(menu))
        {
            component = UserConstants.INNER_LINK;
        }
        else if (StringUtils.isEmpty(menu.getComponent()) && isParentView(menu))
        {
            component = UserConstants.PARENT_VIEW;
        }
        return component;
    }

    /**
     * 是否为菜单内部跳转
     * 
     * @param menu 菜单信息
     * @return 结果
     */
    public boolean isMenuFrame(SysMenu menu)
    {
        return menu.getParentId().intValue() == 0 && UserConstants.TYPE_MENU.equals(menu.getMenuType())
                && menu.getIsFrame().equals(UserConstants.NO_FRAME);
    }

    /**
     * 是否为内链组件
     * 
     * @param menu 菜单信息
     * @return 结果
     */
    public boolean isInnerLink(SysMenu menu)
    {
        return menu.getIsFrame().equals(UserConstants.NO_FRAME) && StringUtils.ishttp(menu.getPath());
    }

    /**
     * 是否为parent_view组件
     * 
     * @param menu 菜单信息
     * @return 结果
     */
    public boolean isParentView(SysMenu menu)
    {
        return menu.getParentId().intValue() != 0 && UserConstants.TYPE_DIR.equals(menu.getMenuType());
    }

    /**
     * 根据父节点的ID获取所有子节点
     * 
     * @param list 分类表
     * @param parentId 传入的父节点ID
     * @return String
     */
    public List<SysMenu> getChildPerms(List<SysMenu> list, int parentId)
    {
        List<SysMenu> returnList = new ArrayList<SysMenu>();
        for (Iterator<SysMenu> iterator = list.iterator(); iterator.hasNext();)
        {
            SysMenu t = (SysMenu) iterator.next();
            // 一、根据传入的某个父节点ID,遍历该父节点的所有子节点
            if (t.getParentId() == parentId)
            {
                recursionFn(list, t);
                returnList.add(t);
            }
        }
        return returnList;
    }

    /**
     * 递归列表
     * 
     * @param list 分类表
     * @param t 子节点
     */
    private void recursionFn(List<SysMenu> list, SysMenu t)
    {
        // 得到子节点列表
        List<SysMenu> childList = getChildList(list, t);
        t.setChildren(childList);
        for (SysMenu tChild : childList)
        {
            if (hasChild(list, tChild))
            {
                recursionFn(list, tChild);
            }
        }
    }

    /**
     * 得到子节点列表
     */
    private List<SysMenu> getChildList(List<SysMenu> list, SysMenu t)
    {
        List<SysMenu> tlist = new ArrayList<SysMenu>();
        Iterator<SysMenu> it = list.iterator();
        while (it.hasNext())
        {
            SysMenu n = (SysMenu) it.next();
            if (n.getParentId().longValue() == t.getMenuId().longValue())
            {
                tlist.add(n);
            }
        }
        return tlist;
    }

    /**
     * 判断是否有子节点
     */
    private boolean hasChild(List<SysMenu> list, SysMenu t)
    {
        return getChildList(list, t).size() > 0;
    }

    /**
     * 内链域名特殊字符替换
     * 
     * @return 替换后的内链域名
     */
    public String innerLinkReplaceEach(String path)
    {
        return StringUtils.replaceEach(path, new String[] { Constants.HTTP, Constants.HTTPS, Constants.WWW, "." },
                new String[] { "", "", "", "/" });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchGrantMenusToTenants(MenuBatchGrantBody body)
    {
        if (body == null)
        {
            throw new ServiceException("请求参数不能为空");
        }
        List<Long> rawMenuIds = body.getMenuIds();
        if (rawMenuIds == null || rawMenuIds.isEmpty())
        {
            throw new ServiceException("请至少勾选一个菜单");
        }
        List<String> customerIds = body.getCustomerIds();
        if (customerIds == null || customerIds.isEmpty())
        {
            throw new ServiceException("请至少选择一个租户");
        }
        boolean grantTenant = Boolean.TRUE.equals(body.getGrantTenant());
        boolean grantAllPosts = Boolean.TRUE.equals(body.getGrantAllPosts());
        boolean grantAllUsers = Boolean.TRUE.equals(body.getGrantAllUsers());
        if (!grantTenant && !grantAllPosts && !grantAllUsers)
        {
            throw new ServiceException("请至少选择一种赋权范围");
        }
        List<Long> menuIds = normalizeBatchGrantMenuIds(rawMenuIds);
        for (Long menuId : menuIds)
        {
            SysMenu menu = menuMapper.selectMenuById(menuId);
            if (menu != null && "1".equals(menu.getIsPlatform()))
            {
                throw new ServiceException("不能将平台管理菜单分配给租户，请取消勾选平台菜单");
            }
        }
        boolean needTenantMenu = grantTenant || grantAllPosts || grantAllUsers;
        String operator = SecurityUtils.getUserIdStr();
        for (String tenantId : customerIds)
        {
            if (StringUtils.isEmpty(tenantId))
            {
                continue;
            }
            String tid = tenantId.trim();
            if (needTenantMenu)
            {
                mergeHcCustomerMenus(tid, menuIds, operator);
            }
            if (grantAllPosts)
            {
                mergeAllPostMenus(tid, menuIds);
            }
            if (grantAllUsers)
            {
                mergeAllUserMenus(tid, menuIds);
            }
        }
        if (!menuIds.isEmpty())
        {
            markMenusDefaultOpenToCustomer(menuIds);
        }
    }

    @Override
    public MenuBatchGrantExistingVo resolveBatchGrantExistingTenantMenuIds(List<String> customerIds)
    {
        MenuBatchGrantExistingVo vo = new MenuBatchGrantExistingVo();
        if (customerIds == null || customerIds.isEmpty())
        {
            return vo;
        }
        Set<Long> intersection = null;
        Set<Long> union = new LinkedHashSet<>();
        for (String tenantId : customerIds)
        {
            if (StringUtils.isEmpty(tenantId))
            {
                continue;
            }
            List<Long> ids = hcCustomerMenuMapper.selectMenuIdsByTenantId(tenantId.trim());
            Set<Long> set = new LinkedHashSet<>();
            if (ids != null)
            {
                for (Long id : ids)
                {
                    if (id != null && id > 0)
                    {
                        set.add(id);
                    }
                }
            }
            union.addAll(set);
            if (intersection == null)
            {
                intersection = new LinkedHashSet<>(set);
            }
            else
            {
                intersection.retainAll(set);
            }
        }
        if (intersection == null)
        {
            intersection = new LinkedHashSet<>();
        }
        Set<Long> partial = new LinkedHashSet<>(union);
        partial.removeAll(intersection);
        vo.setMenuIdsAll(new ArrayList<>(intersection));
        vo.setMenuIdsPartial(new ArrayList<>(partial));
        return vo;
    }

    private void mergeHcCustomerMenus(String tenantId, List<Long> menuIds, String operator)
    {
        List<Long> existingIds = hcCustomerMenuMapper.selectMenuIdsByTenantId(tenantId);
        Set<Long> existing = existingIds != null ? new HashSet<>(existingIds) : new HashSet<>();
        List<HcCustomerMenu> toInsert = new ArrayList<>();
        for (Long menuId : menuIds)
        {
            if (menuId == null || menuId <= 0)
            {
                continue;
            }
            if (!existing.add(menuId))
            {
                continue;
            }
            HcCustomerMenu e = new HcCustomerMenu();
            e.setTenantId(tenantId);
            e.setMenuId(menuId);
            e.setStatus("0");
            e.setIsEnabled("1");
            e.setCreateBy(operator);
            e.setCreateByName(SecurityUtils.getUsernameSafe());
            toInsert.add(e);
        }
        if (!toInsert.isEmpty())
        {
            hcCustomerMenuMapper.batchInsert(toInsert);
        }
    }

    private void mergeAllPostMenus(String tenantId, List<Long> menuIds)
    {
        SysPost query = new SysPost();
        query.setTenantId(tenantId);
        List<SysPost> posts = postMapper.selectPostList(query);
        if (posts == null || posts.isEmpty())
        {
            return;
        }
        for (SysPost post : posts)
        {
            if (post == null || post.getPostId() == null)
            {
                continue;
            }
            List<Long> existing = postMenuMapper.selectMenuListByPostId(post.getPostId());
            Set<Long> have = new HashSet<>();
            if (existing != null)
            {
                have.addAll(existing);
            }
            List<SysPostMenu> toInsert = new ArrayList<>();
            for (Long menuId : menuIds)
            {
                if (menuId == null || menuId <= 0 || have.contains(menuId))
                {
                    continue;
                }
                SysPostMenu pm = new SysPostMenu();
                pm.setPostId(post.getPostId());
                pm.setMenuId(menuId);
                pm.setTenantId(tenantId);
                toInsert.add(pm);
            }
            if (!toInsert.isEmpty())
            {
                postMenuMapper.batchPostMenu(toInsert);
            }
        }
    }

    private void mergeAllUserMenus(String tenantId, List<Long> menuIds)
    {
        SysUser query = new SysUser();
        query.setCustomerId(tenantId);
        List<SysUser> users = userMapper.selectUserList(query);
        if (users == null || users.isEmpty())
        {
            return;
        }
        for (SysUser user : users)
        {
            if (user == null || user.getUserId() == null)
            {
                continue;
            }
            List<Long> existing = userMenuMapper.selectMenuListByUserId(user.getUserId());
            Set<Long> have = new HashSet<>();
            if (existing != null)
            {
                have.addAll(existing);
            }
            List<SysUserMenu> toInsert = new ArrayList<>();
            for (Long menuId : menuIds)
            {
                if (menuId == null || menuId <= 0 || have.contains(menuId))
                {
                    continue;
                }
                SysUserMenu um = new SysUserMenu();
                um.setUserId(user.getUserId());
                um.setMenuId(menuId);
                um.setTenantId(tenantId);
                toInsert.add(um);
            }
            if (!toInsert.isEmpty())
            {
                userMenuMapper.batchUserMenu(toInsert);
            }
        }
    }

    private List<Long> normalizeBatchGrantMenuIds(List<Long> rawMenuIds)
    {
        List<Long> result = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (Long id : rawMenuIds)
        {
            if (id != null && id > 0 && seen.add(id))
            {
                result.add(id);
            }
        }
        return result;
    }
}
