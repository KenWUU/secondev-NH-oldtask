package com.weaver.seconddev.nh.oldtask.util;

import cn.hutool.core.map.MapUtil;
import cn.hutool.http.HttpException;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.weaver.common.hr.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.*;


@Slf4j
@Component
public class OpenApiUtil {
    private volatile String cachedToken;
    private volatile long expireAtMillis; // 过期时间戳
    private static final long REFRESH_INTERVAL_MS = 30 * 60 * 1000L; // 30分钟
    /**
     * @Description: <获取code信息>
     */
    public  String getCode(String host,String corpId) {
        try {
            String url = host + "/papi/openapi/oauth2/authorize?response_type=code&corpid=" + corpId + "&state=ecode";
            String resultCode = HttpRequest.get(url).execute().body();
            return JSONUtil.parseObj(resultCode).getStr("code");
        } catch (Exception e) {
            throw new RuntimeException("获取code信息返回失败:", e);
        }
    }
    /**
     * @Description: <获取accessToken信息>
     */

    public String getAssToken(String OpenApiInfo) {
        JSONObject infoobj = JSONObject.parseObject(OpenApiInfo);
        String Host = Util.null2String(infoobj.getString("Host"));
        String app_key=Util.null2String(infoobj.getString("app_key"));
        String app_secret=Util.null2String(infoobj.getString("app_secret"));
        String corpId = Util.null2String(infoobj.getString("corpId"));
        String token="";
        try {
            String url =Host + "/papi/openapi/oauth2/access_token";
            Map<String, Object> map = MapUtil.builder(new HashMap<String, Object>())
                    .put("app_key", app_key)
                    .put("app_secret", app_secret)
                    .put("code", getCode(Host,corpId))
                    .put("grant_type", "authorization_code")
                    .build();
            String resultToken = HttpRequest.post(url)
                    .form(map)
                    .execute()
                    .body();
            token= JSONUtil.parseObj(resultToken).getStr("accessToken");
        }catch (Exception e){
            //log.error("获取openapi token接口报错：",e,e.getMessage());
            System.out.println("获取openapi token接口报错："+e.toString());
        }
        //log.error("getAssToken OpenApiInfo："+OpenApiInfo+" token："+token);
        return token;
    }

    /**
     * 获取token
     * @param openApiInfo
     * @return
     */
    public synchronized String getAccessToken(String openApiInfo) {
        long now = System.currentTimeMillis();
        if (cachedToken != null && !cachedToken.isEmpty() && now < expireAtMillis) {
            return cachedToken;
        }
        String token = getAssToken(openApiInfo); // 你现有的方法
        if (token != null && !token.isEmpty()) {
            cachedToken = token;
            expireAtMillis = now + REFRESH_INTERVAL_MS;
        }
        return token;
    }



    public String queryEmployee(String access_token,String jobNum, String Host){
        String params="{" +
                "    \"access_token\":\""+access_token+"\"," +
                "    \"jobNumList\":[\""+jobNum+"\"]" +
                "}";
        System.out.println("params:"+params);
        String responseBody = "";
        String id ="";
        try {
            String Url =Host + "/papi/openapi/api/hrm/restful/queryEmployee";
           // System.out.println("url:"+Url);
            HttpResponse response = HttpRequest.post(Url)
                    .header("Content-Type", "application/json")
                    .body(params)
                    .execute();
            responseBody=response.body();
            System.out.println("responseBody:"+responseBody);
            // 1. 解析根节点
            JSONObject root = JSONObject.parseObject(responseBody);

// 2. 拿到外层 data
            JSONObject dataObj = root.getJSONObject("data");
            if (dataObj == null) {
                System.out.println("没有 data 数据");
                return "";
            }

// 3. 拿到数组
            JSONArray dataArray = dataObj.getJSONArray("data");
            if (dataArray == null || dataArray.isEmpty()) {
                System.out.println("data 数组为空，没有员工数据");
                return "";
            }
            JSONObject user = dataArray.getJSONObject(0);
            // 取出 id
            id = user.getString("id");
            //System.out.println("queryEmployee responseBody:"+responseBody);
        } catch (HttpException e) {
            e.printStackTrace();
            //System.out.println("queryEmployee e:"+e.toString());
        }
        return id;
    }
    public List<String> queryEmployee(String access_token, List<String> jobNums, String Host) {
        // 1. 拼接工号数组 JSON
        StringBuilder jobNumArrayStr = new StringBuilder();
        jobNumArrayStr.append("[");
        for (int i = 0; i < jobNums.size(); i++) {
            String jobNum = jobNums.get(i);
            if (jobNum == null || jobNum.trim().isEmpty()) {
                continue; // 跳过空值；若不能跳过，去掉 continue，改为 append ""
            }
            jobNumArrayStr.append("\"").append(jobNum.trim()).append("\"");
            if (i != jobNums.size() - 1) {
                jobNumArrayStr.append(",");
            }
        }
        jobNumArrayStr.append("]");

        // 请求参数
        String params = "{" +
                "    \"access_token\":\"" + access_token + "\"," +
                "    \"jobNumList\":" + jobNumArrayStr +
                "}";

        String responseBody = "";
        List<String> idList = new ArrayList<>();

        try {
            String url = Host + "/papi/openapi/api/hrm/restful/queryEmployee";

            // 发送请求
            HttpResponse response = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(params)
                    .execute();

            responseBody = response.body();

            // 解析
            JSONObject root = JSONObject.parseObject(responseBody);
            JSONObject dataObj = root.getJSONObject("data");
            if (dataObj == null) {
                System.out.println("没有 data 数据");
                return idList;
            }

            JSONArray dataArray = dataObj.getJSONArray("data");
            if (dataArray == null || dataArray.isEmpty()) {
                System.out.println("data 数组为空，没有员工数据");
                return idList;
            }

            // 遍历所有员工，收集 id
            for (int i = 0; i < dataArray.size(); i++) {
                JSONObject user = dataArray.getJSONObject(i);
                String id = user.getString("id");
                idList.add(id);
            }

        } catch (HttpException e) {
            e.printStackTrace();
            System.out.println("queryEmployee 异常：" + e.getMessage());
        }

        return idList;
    }

    /**
     * 创建任务
     * @param params
     * @param OpenApiInfo
     * @return
     */
    public String createTask(String params, String Host){
        String responseBody = "";
        try {
            //String Url =Host + "/papi/secondev/task/create";
            String Url =Host + "/papi/openapi/api/task/v3/create";
            HttpResponse response = HttpRequest.post(Url)
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .body(params)
                    .execute();
            responseBody=response.body();
            System.out.println("createTask responseBody:"+responseBody);
        } catch (HttpException e) {
            e.printStackTrace();
            System.out.println("createTask e:"+e.toString());
        }
        return responseBody;
    }


    //创建文件
    public String upload( String accessToken, String Host,String filename,String base64,String Userid,String size,String contentType){

        String responseBody ="";
        String uploadUrl =Host + "/papi/openapi/api/file/v2/common/upload/base64?access_token="+accessToken;

        System.out.println("uploadUrl:"+uploadUrl+" filename:"+filename+" Userid:"+Userid);

        RestTemplate restTemplate = new RestTemplate();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            // Create the parameters and add the file
            MultiValueMap<String, Object> param = new LinkedMultiValueMap<>();
            param.add("userid", Userid);
            param.add("name", filename);
            param.add("base64", base64);
            param.add("size", size);
            param.add("contentType", contentType);
            param.add("module", "hrm");
            // Create the request entity using the parameters and headers
            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(param, headers);
            // Send the request
            ResponseEntity<String> response = restTemplate.exchange(uploadUrl, HttpMethod.POST, requestEntity, String.class);

            responseBody = response.getBody();
            System.out.println("responseBody:"+responseBody);
        }catch (Exception e){
            e.printStackTrace();
            System.out.println("upload e:"+e.toString());
        }
        return responseBody;
    }
}
