package com.xiaoju.framework.filter;

import com.alibaba.fastjson.JSONObject;
// import com.baijia.cas.client.dto.Account; // 已注释，使用简单登录
// import com.baijia.cas.client.util.AssertionUtils; // 已注释，使用简单登录
import com.xiaoju.framework.constants.enums.StatusCode;
import com.xiaoju.framework.entity.dto.Authority;
import com.xiaoju.framework.entity.dto.User;
import com.xiaoju.framework.entity.exception.CaseServerException;
import com.xiaoju.framework.mapper.AuthorityMapper;
import com.xiaoju.framework.mapper.UserMapper;
import com.xiaoju.framework.util.CodecUtils;
import com.xiaoju.framework.util.CookieUtils;
import org.apache.tomcat.websocket.server.WsFilter;
// import org.jasig.cas.client.util.AssertionHolder; // 已注释，使用简单登录
// import org.jasig.cas.client.validation.Assertion; // 已注释，使用简单登录
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.util.*;

@Component
public class WebSocketFilter extends FilterRegistrationBean<WsFilter> {

    // 保存对应权限的路径匹配列表
    private Map<String, List<String>> roleAuthority = new HashMap<>();

    @Resource
    private AuthorityMapper authorityMapper;
    @Resource
    private UserMapper userMapper;

    @Value("${authority.flag}")
    private Boolean authorityFlag;

    @PostConstruct
    public void init() {

        // authority表中id1，2，3分别表示普通用户、管理员、超管
        for (long i = 1; i < 4; i++) {
            Authority authority = authorityMapper.selectByPrimaryKey(i);
            String[] authorityContent = authority.getAuthorityContent().split(",");

            roleAuthority.put(authority.getAuthorityName(), Arrays.asList(authorityContent));
        }
        setFilter(new WsAuthFilter());
        setUrlPatterns(Arrays.asList("/api/dir/*", "/api/backup/*", "/api/record/*", "/api/file/*", "/api/case/*"));
    }

    class WsAuthFilter extends WsFilter {
        final Logger LOGGER = LoggerFactory.getLogger(WsAuthFilter.class);

        @Override
        public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
            HttpServletRequest req = (HttpServletRequest)request;
            HttpServletResponse resp = (HttpServletResponse)response;
            
            // 简单登录认证 - 从Cookie获取用户名
            String username = CookieUtils.getCookieValue(req, "username");
            if (StringUtils.isEmpty(username)) {
                LOGGER.error("用户未登录");
                JSONObject o = new JSONObject();
                o.put("code", StatusCode.AUTHORITY_ERROR);
                o.put("msg", "用户未登录");
                OutputStream out = response.getOutputStream();
                out.write(o.toJSONString().getBytes("UTF-8"));
                out.flush();
                return;
            }
            
            // 检查数据库中是否已经存在该用户
            User dbuser = userMapper.selectByUserName(username);
            if (dbuser == null) {
                LOGGER.info(username + "用户不存在，需要创建");
                User user = new User();
                //1.生成盐，对密码进行加密再保存到数据库中
                user.setSalt(CodecUtils.generateSalt());
                //2.默认创建管理员权限账号
                user.setAuthorityName("ROLE_ADMIN");
                user.setUsername(username);
                user.setChannel(1);
                user.setProductLineId(1L);
                user.setIsDelete(0);
                //3.将新用户数据保存到数据库中
                try {
                    userMapper.insertSelective(user);
                } catch (Exception e) {
                    LOGGER.error("入库重复需要继续走流程");
                    e.printStackTrace();
                }
            }
            
            try {
                authenticateByCookie(req, username);
                chain.doFilter(request, response);
            } catch (SecurityException e) {
                LOGGER.error("认证失败。", e);
                JSONObject o = new JSONObject();
                o.put("code", StatusCode.AUTHORITY_ERROR);
                o.put("msg", StatusCode.AUTHORITY_ERROR.getMsg());
                OutputStream out = response.getOutputStream();
                out.write(o.toJSONString().getBytes("UTF-8"));
                out.flush();
            }
        }

        private void authenticateByCookie(HttpServletRequest req, String username) {
            if (!authorityFlag) return;
            String authorityName = userMapper.selectByUserName(username).getAuthorityName();

            List<String> authorityContent = roleAuthority.get(StringUtils.isEmpty(authorityName)?"ROLE_USER":authorityName);

            String pathInfo = req.getPathInfo();
            String path;
            if (pathInfo == null) {
                path = req.getServletPath();
            } else {
                path = req.getServletPath() + pathInfo;
            }

            AntPathMatcher antPathMatcher = new AntPathMatcher();
            for (String auth: authorityContent) {
                boolean bRet = antPathMatcher.match(auth, path);
                if (bRet) {
                    LOGGER.info("权限认证成功, auth:" + auth + ", path: " + path);
                    return;
                }
            }
            LOGGER.info("权限认证失败, request path: " + path + "，username: " + username);
            throw new SecurityException("认证失败");
        }
    }
}
