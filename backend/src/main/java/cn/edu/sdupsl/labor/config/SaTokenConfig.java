package cn.edu.sdupsl.labor.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpInterface;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Collections;
import java.util.List;

@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 开启 Sa-Token 注解鉴权 (@SaCheckLogin / @SaCheckRole)
        registry.addInterceptor(new SaInterceptor()).addPathPatterns("/api/**");
    }

    @Bean
    public StpInterface stpInterface(SysUserMapper sysUserMapper) {
        return new StpInterface() {
            @Override
            public List<String> getPermissionList(Object loginId, String loginType) {
                return Collections.emptyList();
            }

            @Override
            public List<String> getRoleList(Object loginId, String loginType) {
                SaSession session = StpUtil.getSessionByLoginId(loginId, false);
                if (session != null) {
                    Object cached = session.get(ClassScopeHelper.SESSION_USER_CTX_KEY);
                    if (cached instanceof UserSessionContext ctx && ctx.getRoleType() != null) {
                        return List.of(ctx.getRoleType());
                    }
                }
                SysUser user = sysUserMapper.selectById(Long.parseLong(String.valueOf(loginId)));
                if (user != null && user.getRoleType() != null) {
                    return List.of(user.getRoleType());
                }
                return Collections.emptyList();
            }
        };
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");
        config.setAllowCredentials(true);
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        config.addExposedHeader("Content-Disposition");
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
