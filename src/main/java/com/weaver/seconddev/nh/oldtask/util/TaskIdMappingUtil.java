package com.weaver.seconddev.nh.oldtask.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 旧任务 ID 与新任务 ID 映射表 dbo.TaskIdMapping。
 */
public final class TaskIdMappingUtil {

    private static final String DEFAULT_REMARK = "任务迁移自动映射";

    private static final String INSERT_SQL =
            "INSERT INTO dbo.TaskIdMapping (OldTaskId, NewTaskId, Remark) VALUES (?, ?, ?)";

    private final SqlServerJdbcUtil mappingDb;

    public TaskIdMappingUtil(SqlServerJdbcUtil mappingDb) {
        this.mappingDb = mappingDb;
    }

    public void insert(String oldTaskId, String newTaskId) {
        insert(oldTaskId, newTaskId, DEFAULT_REMARK);
    }

    public void insert(String oldTaskId, String newTaskId, String remark) {
        if (oldTaskId == null || oldTaskId.trim().isEmpty()) {
            System.out.println("TaskIdMapping 跳过：OldTaskId 为空");
            return;
        }
        if (newTaskId == null || newTaskId.trim().isEmpty()) {
            System.out.println("TaskIdMapping 跳过：NewTaskId 为空, OldTaskId=" + oldTaskId);
            return;
        }
        String finalRemark = (remark == null || remark.trim().isEmpty()) ? DEFAULT_REMARK : remark.trim();
        try (Connection conn = mappingDb.open();
             PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
            ps.setString(1, oldTaskId.trim());
            ps.setString(2, newTaskId.trim());
            ps.setString(3, finalRemark);
            ps.executeUpdate();
            System.out.println("TaskIdMapping 已写入: " + oldTaskId + " -> " + newTaskId);
        } catch (SQLException e) {
            System.out.println("TaskIdMapping 写入失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 解析单条新任务 ID（当前 Demo 每次只创建 1 条，取列表第一个）。
     */
    public static String parseNewTaskIdFromResponse(String createTaskResponse) {
        List<String> ids = parseNewTaskIdsFromResponse(createTaskResponse);
        return ids.isEmpty() ? null : ids.get(0);
    }

    /**
     * 从 createTask 批量接口响应解析新任务 ID 列表。
     * 格式：data.resultList[].id（status=success）或 data.taskIds[]。
     */
    public static List<String> parseNewTaskIdsFromResponse(String createTaskResponse) {
        if (createTaskResponse == null || createTaskResponse.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            JSONObject root = JSON.parseObject(createTaskResponse);
            if (root == null) {
                return Collections.emptyList();
            }
            Integer code = root.getInteger("code");
            if (code != null && code != 200) {
                System.out.println("createTask 失败: code=" + code + ", msg=" + root.getString("msg"));
                return Collections.emptyList();
            }
            Boolean status = root.getBoolean("status");
            if (status != null && !status) {
                System.out.println("createTask 失败: status=false, msg=" + root.getString("msg"));
                return Collections.emptyList();
            }

            JSONObject data = root.getJSONObject("data");
            if (data == null) {
                return Collections.emptyList();
            }

            List<String> ids = new ArrayList<>();

            JSONArray resultList = data.getJSONArray("resultList");
            if (resultList != null && !resultList.isEmpty()) {
                for (int i = 0; i < resultList.size(); i++) {
                    JSONObject item = resultList.getJSONObject(i);
                    if (item == null) {
                        continue;
                    }
                    String itemStatus = item.getString("status");
                    if (itemStatus != null && !"success".equalsIgnoreCase(itemStatus.trim())) {
                        continue;
                    }
                    String id = item.getString("id");
                    if (id != null && !id.trim().isEmpty()) {
                        ids.add(id.trim());
                    }
                }
            }

            if (ids.isEmpty()) {
                JSONArray taskIds = data.getJSONArray("taskIds");
                if (taskIds != null) {
                    for (int i = 0; i < taskIds.size(); i++) {
                        String id = taskIds.getString(i);
                        if (id != null && !id.trim().isEmpty()) {
                            ids.add(id.trim());
                        }
                    }
                }
            }

            return ids;
        } catch (Exception e) {
            System.out.println("解析新任务ID失败: " + e.getMessage());
            return Collections.emptyList();
        }
    }
}
