package com.weaver.seconddev.nh.oldtask.util;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.weaver.common.hr.util.Util;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.util.Base64;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OldTaskSyncUtil {

    //开放平台信息
    private static final String OpenApiInfo="{\"Host\":\"https://tasktest.csair.com\",\"app_key\":\"810efc2b3d4de271aa2deda4d19d2d70\",\"app_secret\":\"9ac13f049061a3b42bfcae10f5436243\",\"corpId\":\"ce2d82e3871d95042d0df6298c9b37ad\"}";
    private static final OpenApiUtil openApiUtil = new OpenApiUtil();
    private static final JSONObject infoobj = JSONObject.parseObject(OpenApiInfo);
    private static final String Host = Util.null2String(infoobj.getString("Host"));
    private static final String userid ="1011005709321774360";

    //附件下载
    private static final String ATTACHMENT_SERVICE_URL ="http://10.79.15.26/SM/WebServices/LeaderBriefReportWebServiceForOaj.asmx/GetOtherSystemAttachmentEntity";
    //旧系统数据库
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

    /**
     * 同步已完成任务
     */
    public void syncFinshTask(){
        System.out.println("syncFinshTask start");
        TaskIdMappingUtil taskIdMapping = new TaskIdMappingUtil(mappingDb);
        long startTime = System.currentTimeMillis();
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
                    taskIdMapping.insert(TASK_ID, newTaskId);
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


    /**
     * 同步附件：从旧系统拉取字节后上传至新系统开放平台。
     */
    public void syncFile(){
        System.out.println("syncFile start");
        long startTime = System.currentTimeMillis();
        try (Connection conn = db.open();
             Statement stMain = conn.createStatement()) {
            String sql = "select * "
                    + "from [TASK].[TASK].[EHOME_TASK_ATTACHMENT]  "
                    + "where TASK_ID = '52978'";
            String accessToken = openApiUtil.getAccessToken(OpenApiInfo);
            System.out.println("access_token:" + accessToken);
            try (ResultSet rs = stMain.executeQuery(sql)) {
                while (rs.next()) {
                    String TASK_ID = rs.getString("TASK_ID");
                    String ATTACHMENT_NAME = rs.getString("ATTACHMENT_NAME");
                    String contentType = getContentTypeByFileName(ATTACHMENT_NAME);
                    String ATTACHMENT_SRC = rs.getString("ATTACHMENT_SRC");
                    String ATTACHMENT_SIZE = rs.getString("ATTACHMENT_SIZE");
                    String systemCode = "NCOV";


                    System.out.println("处理附件 TASK_ID=" + TASK_ID
                            + " fileName=" + ATTACHMENT_NAME
                            + " contentType=" + contentType
                            + " src=" + ATTACHMENT_SRC
                            + " systemCode=" + systemCode);

                    AttachmentFetchResult fetchResult = getOtherSystemAttachment(ATTACHMENT_SRC, systemCode.trim());
                    if (!fetchResult.success) {
                        System.out.println("getOtherSystemAttachment 失败: " + fetchResult.errorMessage);
                        continue;
                    }
                    String base64 = Base64.getEncoder().encodeToString(fetchResult.fileBytes);
                    String uploadUserId = userid;


                    String uploadResp = openApiUtil.upload(accessToken, Host, ATTACHMENT_NAME, base64, uploadUserId,ATTACHMENT_SIZE,contentType);
                    String fileId = parseUploadFileId(uploadResp);
                    System.out.println("upload fileid  " + fileId);
                    System.out.println("upload 响应  " + uploadResp);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            System.out.println("e:" + e);
        }
        long costMs = System.currentTimeMillis() - startTime;
        System.out.println("syncFile end, 耗时: " + costMs + " ms");
    }

    /**
     * 根据文件名（含扩展名）获取 MIME 类型，用于 upload 的 contentType。
     */
    /**
     * Parse fileid from upload response data.
     */
    public static String parseUploadFileId(String uploadResp) {
        if (uploadResp == null || uploadResp.trim().isEmpty()) {
            return "";
        }
        try {
            JSONObject root = JSONObject.parseObject(uploadResp);
            JSONObject data = root.getJSONObject("data");
            return data == null ? "" : Util.null2String(data.getString("fileid"));
        } catch (Exception e) {
            System.out.println("parse upload fileid failed: " + e.getMessage());
            return "";
        }
    }

    /**
     * Get MIME type by file name.
     */
    public static String getContentTypeByFileName(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return "application/octet-stream";
        }
        String name = fileName.trim().toLowerCase();
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            switch (name.substring(dot + 1)) {
                case "pdf":
                    return "application/pdf";
                case "doc":
                    return "application/msword";
                case "docx":
                    return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                case "xls":
                    return "application/vnd.ms-excel";
                case "xlsx":
                    return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                case "ppt":
                    return "application/vnd.ms-powerpoint";
                case "pptx":
                    return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
                case "txt":
                    return "text/plain";
                case "csv":
                    return "text/csv";
                case "xml":
                    return "application/xml";
                case "json":
                    return "application/json";
                case "zip":
                    return "application/zip";
                case "rar":
                    return "application/x-rar-compressed";
                case "7z":
                    return "application/x-7z-compressed";
                case "jpg":
                case "jpeg":
                    return "image/jpeg";
                case "png":
                    return "image/png";
                case "gif":
                    return "image/gif";
                case "bmp":
                    return "image/bmp";
                case "webp":
                    return "image/webp";
                case "mp4":
                    return "video/mp4";
                case "mp3":
                    return "audio/mpeg";
                default:
                    break;
            }
        }
        String guessed = URLConnection.guessContentTypeFromName(fileName);
        return (guessed != null && !guessed.isEmpty()) ? guessed : "application/octet-stream";
    }

    /**
     * 从附件路径中提取文件名（最后一段路径）。
     * 例如 {@code attachment/2025/1013/50458/504585bbd98c5-6b37-4a25-adb6-99857c19a281.pdf}
     * → {@code 504585bbd98c5-6b37-4a25-adb6-99857c19a281.pdf}
     *
     * @param attachmentUrl 附件相对路径
     * @return 文件名；入参为空时返回空字符串
     */
    public static String extractFileName(String attachmentUrl) {
        if (attachmentUrl == null || attachmentUrl.trim().isEmpty()) {
            return "";
        }
        Path fileName = Paths.get(attachmentUrl.trim()).getFileName();
        return fileName != null ? fileName.toString() : attachmentUrl.trim();
    }

    /**
     * 调用 GetOtherSystemAttachmentEntity 获取其他系统附件。
     *
     * @param attachmentUrl 附件路径，如 attachment/2025/1013/50458/xxx.pdf
     * @param systemCode    系统标识，如 NCOV
     * @return 成功时 fileBytes 有值；失败时 success=false 且 errorMessage 有说明
     */
    public AttachmentFetchResult getOtherSystemAttachment(String attachmentUrl, String systemCode) {
        AttachmentFetchResult result = new AttachmentFetchResult();
        try {
            HttpResponse response = HttpRequest.post(ATTACHMENT_SERVICE_URL)
                    .form("attachmentUrl", attachmentUrl)
                    .form("systemCode", systemCode)
                    .timeout(120_000)
                    .execute();
            String xml = response.body();
            if (!response.isOk()) {
                result.errorMessage = "HTTP " + response.getStatus();
                return result;
            }
            Document doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            String status = getXmlTagText(doc, "Status");
            if (!"1".equals(status)) {
                result.errorMessage = "Status=" + status;
                return result;
            }
            String base64 = getXmlTagText(doc, "AttachmentByteArray");
            if (base64 == null || base64.trim().isEmpty()) {
                result.errorMessage = "AttachmentByteArray 为空";
                return result;
            }
            result.fileBytes = Base64.getDecoder().decode(base64.trim());
            result.success = true;
        } catch (Exception e) {
            result.errorMessage = e.getMessage();
            System.out.println("getOtherSystemAttachment 失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 将附件字节保存到本地（路径由你指定，需包含文件名）。
     * 示例：D:/download/任务附件.pdf 或 E:\\temp\\file.pdf
     */
    public String saveFileToLocal(byte[] fileBytes, String localFilePath) throws IOException {
        if (fileBytes == null || fileBytes.length == 0) {
            throw new IllegalArgumentException("fileBytes 为空");
        }
        if (localFilePath == null || localFilePath.trim().isEmpty()) {
            throw new IllegalArgumentException("localFilePath 为空");
        }
        Path path = Paths.get(localFilePath.trim());
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(path, fileBytes);
        String absolute = path.toAbsolutePath().toString();
        System.out.println("文件已保存: " + absolute + " (" + fileBytes.length + " bytes)");
        return absolute;
    }

    /**
     * 拉取附件并直接保存到本地指定路径。
     */
    public AttachmentFetchResult downloadAttachmentToLocal(
            String attachmentUrl, String systemCode, String localFilePath) {
        AttachmentFetchResult result = getOtherSystemAttachment(attachmentUrl, systemCode);
        if (!result.success) {
            return result;
        }
        try {
            result.savedPath = saveFileToLocal(result.fileBytes, localFilePath);
        } catch (IOException e) {
            result.success = false;
            result.errorMessage = "保存本地失败: " + e.getMessage();
            System.out.println(result.errorMessage);
        }
        return result;
    }

    private static String getXmlTagText(Document doc, String tagName) {
        NodeList nodes = doc.getElementsByTagName(tagName);
        return nodes.getLength() > 0 ? nodes.item(0).getTextContent() : null;
    }

    public static class AttachmentFetchResult {
        public boolean success;
        public byte[] fileBytes;
        public String errorMessage;
        /** 保存到本地后的绝对路径（仅 downloadAttachmentToLocal 或手动 save 后赋值） */
        public String savedPath;
    }

}
