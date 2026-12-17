# SPD MySQL 结构脚本（SqlInit）

配置见 `spd-admin/.../application.yml` → `spd.sql.init.*`。  
脚本根路径：`classpath:sql/mysql/`，自动执行的相对目录为 **`material/`**。

## 何时执行

| 模式 | 条件 | 清单键 |
|------|------|--------|
| upgrade | `upgrade-only=true` 且 `schema-version` ≠ 库内 `applied_version` | `upgrade-scripts` |
| full | 空库或 `upgrade-only=false` | `full-scripts` |

改 DDL / 菜单后必须 **bump `spd.sql.init.schema-version`**；执行有错误时 **不会** 写 `applied_version`（见约定 §10.4.8）。

## Canonical 自动脚本（material/）

与配置清单一致（缺文件会被跳过，但不应再写幽灵文件名）：

**upgrade（存量）**：`procedure.sql` → `column.sql` → `mat_scm_archive.sql` → `view.sql` → `menu.sql` → `menu_dir_restructure.sql` → `insert.sql` → `sql_init_manual_menu.sql`

**full（空库）**：`table.sql` → `column.sql` → `mat_scm_archive.sql` → `view.sql` → `trigger.sql` → `procedure.sql` → `function.sql` → `menu.sql` → `menu_dir_restructure.sql` → `insert.sql` → `focus18_data.sql` → `sql_init_manual_menu.sql`

设备域在同级 `equipment/`，由设备相关初始化路径加载（勿与 material 清单混用）。

## `_manual/`（非自动）

[`material/_manual/`](material/_manual/) 存放历史一次性 / 手工运维脚本，**不在** upgrade/full 清单中。  
正式结构变更请写入 `table.sql` + `column.sql`（双轨）并 bump 版本。

## 加列纪律

1. **本库业务表**：`table.sql` 全量 CREATE 与 `column.sql` 存量补丁同步。  
2. **加列**：优先原生幂等（MySQL 8.0.12+：`ADD COLUMN IF NOT EXISTS`）；兼容 5.7 可用已加固的 `CALL add_table_column`（**缺表跳过**，勿污染 `hasError`）。  
3. **禁止**向 SPD `column.sql` 写入外库表（`scm_*` 云端、遗留 `zs_tp_*` 等）的补列 CALL；该类脚本属于 SCM/对应仓库。  
4. 过程序 `add_table_column` 仅作存量兼容，**不要**再作为跨系统批量补丁入口。
