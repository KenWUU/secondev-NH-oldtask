package com.weaver.seconddev.nh.oldtask;




import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.weaver.common.hr.util.Util;
import com.weaver.seconddev.nh.oldtask.util.OpenApiUtil;
import com.weaver.seconddev.nh.oldtask.util.SqlServerJdbcUtil;
import com.weaver.seconddev.nh.oldtask.util.TaskIdMappingUtil;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.*;

public class Demo {

    public static void main(String[] args) {
       // String OpenApiInfo="{\"Host\":\"https://oa-stg.bgyfw.com\",\"app_key\":\"7d082cb02e3a6710b555e611c96af2a\",\"app_secret\":\"d16d7c1c8ed64f71d7f33811e52e1559\",\"corpId\":\"8dd9600915dfa11196e26546acbf4ca3\"}";
        String OpenApiInfo="{\"Host\":\"https://tasktest.csair.com\",\"app_key\":\"810efc2b3d4de271aa2deda4d19d2d70\",\"app_secret\":\"9ac13f049061a3b42bfcae10f5436243\",\"corpId\":\"ce2d82e3871d95042d0df6298c9b37ad\"}";

        OpenApiUtil openApiUtil = new OpenApiUtil();

        JSONObject infoobj = JSONObject.parseObject(OpenApiInfo);
        String Host = Util.null2String(infoobj.getString("Host"));


        String access_token1=openApiUtil.getAccessToken(OpenApiInfo);
        System.out.println("access_token:"+access_token1);
         /*
        String queryEmployee=openApiUtil.queryEmployee(access_token1,"xielin06",Host);
        System.out.println("queryEmployee:"+queryEmployee);



        List<String> jobNums = new ArrayList<>();
        jobNums.add("xielin06");
        jobNums.add("zhuzhiguang");
        jobNums.add("zhuzhiguang");
        List<String> empIds = openApiUtil.queryEmployee(access_token1, jobNums, Host);
        System.out.println("queryEmployee empIds:"+empIds.toString());

         */






        SqlServerJdbcUtil db = new SqlServerJdbcUtil(
                "10.79.15.28",
                5757,
                "TASK",
                "OA_CONNECTOR_APP",
                "OA@2019$!qwe"
        );

        // 任务 ID 映射库（请按实际环境修改，并执行 resources/sql/task_id_mapping.sql 建表）
        SqlServerJdbcUtil mappingDb = new SqlServerJdbcUtil(
                "127.0.0.1",
                1433,
                "oldtask",
                "sa",
                "root"
        );
        TaskIdMappingUtil taskIdMapping = new TaskIdMappingUtil(mappingDb);

        long startTime = System.currentTimeMillis();
        System.out.println("start");


        try (Connection conn = db.open();
             Statement stMain = conn.createStatement();
             Statement stSub = conn.createStatement()) {
            System.out.println("--------------------------任务主表（存储任务基本信息）EHOME_TASK----------------------------start");
            String sql = "select * from [TASK].[TASK].[EHOME_TASK] where TASK_STATUS=1 and  TASK_ID ='52925'";
            try (ResultSet rs = stMain.executeQuery(sql)) {
                while (rs.next()) {
                    // 字段取值
                    String TASK_ID = rs.getString("TASK_ID");//任务id
                    String TASK_CONTENT = rs.getString("TASK_CONTENT");//任务内容
                    String CHECK_USER_ID = rs.getString("CHECK_USER_ID");//审核人id
                    String CHECK_USER_NAME = rs.getString("CHECK_USER_NAME");//审核人姓名
                    String DEADLINE = null;//完成时限
                    java.sql.Timestamp deadlineTimestamp = rs.getTimestamp("DEADLINE");
                    if (deadlineTimestamp != null) {
                        DEADLINE = new SimpleDateFormat("yyyy-MM-dd").format(deadlineTimestamp);
                    }
                    String TASK_STATUS = rs.getString("TASK_STATUS");//任务状态
                    double  TASK_COMPLETE_PERCENT = rs.getDouble("TASK_COMPLETE_PERCENT");//任务进度
                    String CREATOR_ID = rs.getString("CREATOR_ID");//创建人id
                    String CREATOR_NAME = rs.getString("CREATOR_NAME");//创建人姓名
                    String CREATE_TIME = rs.getString("CREATE_TIME");//创建时间
                    String ACTIVITY_FLAG = rs.getString("ACTIVITY_FLAG");//是否有效
                    String PARENT_ID = rs.getString("PARENT_ID");//父级id
                    String ROOT_ID = rs.getString("ROOT_ID");//根任务id
                    String TASK_START_TIME = null;//任务开始时间
                    java.sql.Timestamp taskStartTimestamp = rs.getTimestamp("TASK_START_TIME");
                    if (taskStartTimestamp != null) {
                        TASK_START_TIME = new SimpleDateFormat("yyyy-MM-dd").format(taskStartTimestamp);
                    }
                    String TASK_REMINDER_TIME = rs.getString("TASK_REMINDER_TIME");//任务提醒时间
                    String PRIORITY_LEVEL = rs.getString("PRIORITY_LEVEL");//优先级 0 普通 1 中 2 高  任务紧急程度（urgency(非常紧急), high(紧急), normal(正常)）
                    String urgencyLevel;
                    switch (PRIORITY_LEVEL) {
                        case "0":
                            urgencyLevel = "normal";    // 普通 → 正常
                            break;
                        case "1":
                            urgencyLevel = "high";      // 中 → 紧急
                            break;
                        case "2":
                            urgencyLevel = "urgency";   // 高 → 非常紧急
                            break;
                        default:
                            urgencyLevel = "normal";    // 空值/异常默认正常
                    }
                    String FINISH_TIME = rs.getString("FINISH_TIME");//结束时间
                    String CHECK_USER_DEPT_ID = rs.getString("CHECK_USER_DEPT_ID");//审核人部门id
                    String CREATOR_DEPT_ID = rs.getString("CREATOR_DEPT_ID");//创建人部门id
                    String LATEST_MESSAGE_TIME = null;//最新消息时间
                    java.sql.Timestamp latestMessageTimestamp = rs.getTimestamp("LATEST_MESSAGE_TIME");
                    if (latestMessageTimestamp != null) {
                        LATEST_MESSAGE_TIME = new SimpleDateFormat("yyyy-MM-dd").format(latestMessageTimestamp);
                    }

                    String FROM_SYS_CODE = rs.getString("FROM_SYS_CODE");//系统标识
                    String FROM_SYS_NAME = rs.getString("FROM_SYS_NAME");//系统名称
                    String FROM_RESOURCE_ID = rs.getString("FROM_RESOURCE_ID");//业务模块id
                    String FROM_RESOURCE_TITLE = rs.getString("FROM_RESOURCE_TITLE");//业务模块名
                    String MOULD_ID = rs.getString("MOULD_ID");//模版id
                    String Remark = rs.getString("Remark");//备注

                    // 打印输出
                    System.out.println("TASK_ID：" + TASK_ID + " 任务id，"
                            + "TASK_CONTENT：" + TASK_CONTENT + " 任务内容，"
                            + "CHECK_USER_ID：" + CHECK_USER_ID + " 审核人id，"
                            + "CHECK_USER_NAME：" + CHECK_USER_NAME + " 审核人姓名，"
                            + "DEADLINE：" + DEADLINE + " 完成时限，"
                            + "TASK_STATUS：" + TASK_STATUS + " 任务状态，"
                            + "TASK_COMPLETE_PERCENT：" + TASK_COMPLETE_PERCENT + " 任务进度，"
                            + "CREATOR_ID：" + CREATOR_ID + " 创建人id，"
                            + "CREATOR_NAME：" + CREATOR_NAME + " 创建人姓名，"
                            + "CREATE_TIME：" + CREATE_TIME + " 创建时间，"
                            + "ACTIVITY_FLAG：" + ACTIVITY_FLAG + " 是否有效，"
                            + "PARENT_ID：" + PARENT_ID + " 父级id，"
                            + "ROOT_ID：" + ROOT_ID + " 根任务id，"
                            + "TASK_START_TIME：" + TASK_START_TIME + " 任务开始时间，"
                            + "TASK_REMINDER_TIME：" + TASK_REMINDER_TIME + " 任务提醒时间，"
                            + "PRIORITY_LEVEL：" + PRIORITY_LEVEL + " 优先级，"
                            + "FINISH_TIME：" + FINISH_TIME + " 结束时间，"
                            + "CHECK_USER_DEPT_ID：" + CHECK_USER_DEPT_ID + " 审核人部门id，"
                            + "CREATOR_DEPT_ID：" + CREATOR_DEPT_ID + " 创建人部门id，"
                            + "LATEST_MESSAGE_TIME：" + LATEST_MESSAGE_TIME + " 最新消息时间，"
                            + "FROM_SYS_CODE：" + FROM_SYS_CODE + " 系统标识，"
                            + "FROM_SYS_NAME：" + FROM_SYS_NAME + " 系统名称，"
                            + "FROM_RESOURCE_ID：" + FROM_RESOURCE_ID + " 业务模块id，"
                            + "FROM_RESOURCE_TITLE：" + FROM_RESOURCE_TITLE + " 业务模块名，"
                            + "MOULD_ID：" + MOULD_ID + " 模版id，"
                            + "Remark：" + Remark + " 备注");
                    //抄送人

                    List<String> csJobNumList = new ArrayList<>();
                    String ccSql = "select * from [TASK].[TASK].[EHOME_TASK_CC_USER] where TASK_ID='" + TASK_ID + "'";
                    try (ResultSet ccRs = stSub.executeQuery(ccSql)) {
                        while (ccRs.next()) {
                            String USER_ID = ccRs.getString("USER_ID");//抄送人id
                            String USER_NAME = ccRs.getString("USER_NAME");//抄送人名
                            System.out.println("USER_ID:"+USER_ID+" USER_NAME:"+USER_NAME);
                            if (USER_ID != null && !USER_ID.trim().isEmpty()) {
                                csJobNumList.add(USER_ID.trim());
                            }


                        }

                    }
                    //参与人
                    List<String> cyJobNumList = new ArrayList<>();
                    String cySql = "select * from [TASK].[TASK].[EHOME_TASK_EXEC_USER] where TASK_ID='" + TASK_ID + "'";
                    try (ResultSet cyRs = stSub.executeQuery(cySql)) {
                        while (cyRs.next()) {

                            // 执行人id
                            String USER_ID = cyRs.getString("USER_ID");
                            // 执行人姓名
                            String USER_NAME = cyRs.getString("USER_NAME");
                            // 执行进度
                            String EXEC_PERCENT = cyRs.getString("EXEC_PERCENT");
                            // 执行状态
                            String EXEC_STATUS = cyRs.getString("EXEC_STATUS");
                            // 是否已提醒 1为已提醒
                            String IS_REMINDED = cyRs.getString("IS_REMINDED");
                            // 是否有效
                            String TASK_ACTIVITY_FLAG = cyRs.getString("TASK_ACTIVITY_FLAG");
                            // 任务状态
                            String TASK_STATUS_detail = cyRs.getString("TASK_STATUS");
                            // 任务创建人
                            String TASK_CREATOR_ID = cyRs.getString("TASK_CREATOR_ID");
                            // 任务审核人id
                            String TASK_CHECK_USER_ID = cyRs.getString("TASK_CHECK_USER_ID");
                            // 任务结束时间
                            java.sql.Timestamp TASK_FINISH_TIME = cyRs.getTimestamp("TASK_FINISH_TIME");
                            // 执行结束时间
                            java.sql.Timestamp EXEC_FINISH_TIME = cyRs.getTimestamp("EXEC_FINISH_TIME");
                            // 最近一次执行时间
                            java.sql.Timestamp LATEST_EXEC_TIME = cyRs.getTimestamp("LATEST_EXEC_TIME");
                            // 最近一次执行内容
                            String LATEST_EXEC_DETAIL = cyRs.getString("LATEST_EXEC_DETAIL");
                            // 执行人部门id
                            String USER_DEPT_ID = cyRs.getString("USER_DEPT_ID");
                            // 执行人部门名称
                            String USER_DEPT_NAME = cyRs.getString("USER_DEPT_NAME");


                            System.out.println("任务id=" + TASK_ID
                                    + ", 执行人id=" + USER_ID
                                    + ", 执行人姓名=" + USER_NAME
                                    + ", 执行进度=" + EXEC_PERCENT
                                    + ", 执行状态=" + EXEC_STATUS
                                    + ", 是否已提醒=" + IS_REMINDED
                                    + ", 是否有效=" + TASK_ACTIVITY_FLAG
                                    + ", 任务状态=" + TASK_STATUS
                                    + ", 任务创建人=" + TASK_CREATOR_ID
                                    + ", 任务审核人id=" + TASK_CHECK_USER_ID
                                    + ", 任务结束时间=" + TASK_FINISH_TIME
                                    + ", 执行结束时间=" + EXEC_FINISH_TIME
                                    + ", 最近一次执行时间=" + LATEST_EXEC_TIME
                                    + ", 最近一次执行内容=" + LATEST_EXEC_DETAIL
                                    + ", 执行人部门id=" + USER_DEPT_ID
                                    + ", 执行人部门名称=" + USER_DEPT_NAME);

                            if (USER_ID != null && !USER_ID.trim().isEmpty()) {
                                cyJobNumList.add(USER_ID.trim());
                            }


                        }

                    }



                    String access_token=openApiUtil.getAccessToken(OpenApiInfo);
                    System.out.println("access_token:"+access_token);
                    //抄送人
                    List<String> csempIds = openApiUtil.queryEmployee(access_token, csJobNumList, Host);
                    List<Map<String, Object>> sharerIds = new ArrayList<>();
                    if (csempIds != null) {
                        for (String empId : csempIds) {
                            if (empId == null || empId.trim().isEmpty()) {
                                continue;
                            }
                            Map<String, Object> sharer = new HashMap<>();
                            sharer.put("sid", Long.parseLong(empId.trim()));  // 若接口要字符串则用 empId.trim()
                            sharer.put("entryType", "user");
                            sharerIds.add(sharer);
                        }
                    }
                    System.out.println("sharerIds:"+sharerIds.toString());
                    //参与人
                    List<String> cyempIds = openApiUtil.queryEmployee(access_token, cyJobNumList, Host);
                    System.out.println("cyempIds:"+cyempIds.toString());

                    // 1. 最外层参数
                    Map<String, Object> param = new HashMap<>();
                    param.put("access_token", access_token);
                    param.put("userid", openApiUtil.queryEmployee(access_token,CREATOR_ID,Host));
                    // 2. 任务列表
                    List<Map<String, Object>> dataList = new ArrayList<>();
                    Map<String, Object> data = new HashMap<>();
                    //data.put("id", 5717019059734132039L);
                    data.put("name", TASK_CONTENT);
                    data.put("content", TASK_CONTENT);
                    data.put("manager", openApiUtil.queryEmployee(access_token,CREATOR_ID,Host));
                    data.put("beginDate", TASK_START_TIME);
                    data.put("dueDate", DEADLINE);
                    data.put("progress", TASK_COMPLETE_PERCENT);
                    data.put("attachments", null);//附件
                    data.put("priority", urgencyLevel);
                    data.put("participanterIds",cyempIds);
                    data.put("commonFormData", null);
                    data.put("taskTypeFormData", null);
                    data.put("sharerIds", sharerIds);
                    dataList.add(data);
                    param.put("propertyDataList", dataList);
                    String paramsJson = JSON.toJSONString(param);
                    System.out.println("paramsJson:"+paramsJson);
                    String createTask=openApiUtil.createTask( paramsJson ,Host);
                    System.out.println("createTask:"+createTask);
                    String newTaskId = TaskIdMappingUtil.parseNewTaskIdFromResponse(createTask);
                    System.out.println("--------------------------newTaskId----------------------------"+newTaskId);
                    //taskIdMapping.insert(TASK_ID, newTaskId);
                }
            }
            System.out.println("--------------------------任务主表（存储任务基本信息）EHOME_TASK----------------------------end");



        } catch (SQLException e) {
            e.printStackTrace();
            System.out.println("e:"+e);
        }







        System.out.println("end");
        long costMs = System.currentTimeMillis() - startTime;
        System.out.println("总耗时: " + costMs + " ms (" + (costMs / 1000.0) + " s)");
    }
}