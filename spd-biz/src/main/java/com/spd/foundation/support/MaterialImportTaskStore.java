package com.spd.foundation.support;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.spd.foundation.dto.MaterialImportAddDto;
import com.spd.foundation.dto.MaterialImportUpdateDto;

/**
 * 耗材导入分块任务（内存会话）：解析一次、按块落库并回报真实进度。
 */
@Component
public class MaterialImportTaskStore
{
    private static final long TTL_MS = 45L * 60L * 1000L;

    private final ConcurrentHashMap<String, Task<?>> tasks = new ConcurrentHashMap<>();

    public String putAdd(List<MaterialImportAddDto> list, String operName, String tenantId,
        Set<String> allocatedCodes, Map<String, Long> unitNameToIdCache, CodeSeq codeSeq, int dataRows)
    {
        purgeExpired();
        String id = UUID.randomUUID().toString().replace("-", "");
        AddTask t = new AddTask();
        t.list = list;
        t.operName = operName;
        t.tenantId = tenantId;
        t.allocatedCodes = allocatedCodes;
        t.unitNameToIdCache = unitNameToIdCache;
        t.codeSeq = codeSeq;
        t.dataRows = dataRows;
        t.createdAt = System.currentTimeMillis();
        tasks.put(id, t);
        return id;
    }

    public String putUpdate(List<MaterialImportUpdateDto> list, String operName, String tenantId,
        Map<String, Long> unitNameToIdCache, Map<String, Long> factoryNameToIdCache, int dataRows)
    {
        purgeExpired();
        String id = UUID.randomUUID().toString().replace("-", "");
        UpdateTask t = new UpdateTask();
        t.list = list;
        t.operName = operName;
        t.tenantId = tenantId;
        t.unitNameToIdCache = unitNameToIdCache;
        t.factoryNameToIdCache = factoryNameToIdCache;
        t.dataRows = dataRows;
        t.createdAt = System.currentTimeMillis();
        tasks.put(id, t);
        return id;
    }

    @SuppressWarnings("unchecked")
    public AddTask getAdd(String taskId)
    {
        Task<?> t = tasks.get(taskId);
        if (!(t instanceof AddTask))
        {
            return null;
        }
        return (AddTask) t;
    }

    @SuppressWarnings("unchecked")
    public UpdateTask getUpdate(String taskId)
    {
        Task<?> t = tasks.get(taskId);
        if (!(t instanceof UpdateTask))
        {
            return null;
        }
        return (UpdateTask) t;
    }

    public void remove(String taskId)
    {
        if (taskId != null)
        {
            tasks.remove(taskId);
        }
    }

    private void purgeExpired()
    {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Task<?>>> it = tasks.entrySet().iterator();
        while (it.hasNext())
        {
            Map.Entry<String, Task<?>> e = it.next();
            if (e.getValue() == null || now - e.getValue().createdAt > TTL_MS)
            {
                it.remove();
            }
        }
    }

    public static class CodeSeq
    {
        public int gzNext;
        public int dzNext;
        public int sjNext;
        public int plainNext;
    }

    public abstract static class Task<T>
    {
        public List<T> list;
        public String operName;
        public String tenantId;
        public int dataRows;
        public int imported;
        public int nextOffset;
        public long createdAt;
    }

    public static class AddTask extends Task<MaterialImportAddDto>
    {
        public Set<String> allocatedCodes;
        public Map<String, Long> unitNameToIdCache;
        public CodeSeq codeSeq;
        /** 库房分类 ID → 衡水编码前缀（GZ/DZ/SJ），避免逐行查库 */
        public Map<Long, String> storeroomPrefixCache = new java.util.HashMap<>();
        /** 产品名称 → 拼音简码缓存 */
        public Map<String, String> referredNameCache = new java.util.HashMap<>();
    }

    public static class UpdateTask extends Task<MaterialImportUpdateDto>
    {
        public Map<String, Long> unitNameToIdCache;
        public Map<String, Long> factoryNameToIdCache;
    }
}
