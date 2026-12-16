package com.muzhi.minierp.security;

import com.muzhi.minierp.enums.DefaultRoleEnum;
import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.model.AgentIdentity;
import com.muzhi.minierp.model.SalespersonIdentity;
import com.muzhi.minierp.model.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * Security context helper methods.
 */
public final class SecurityUtils {

    private SecurityUtils() { }

    /**
     * 获取当前登录用户信息
     * @author Mr.Muzhi
     * @since 2026/12/2 16:57
     * @return UserPrincipal
     */
    public static UserPrincipal getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal currentUser)) {
            return null;
        }
        return currentUser;
    }

    /**
     * 获取当前登录销售员
     * @author Mr.Muzhi
     * @since 2026/12/2 16:57
     * @return 当前销售员身份，不为空
     * @throws BadCredentialsException 当前用户未登录
     * @throws AccessDeniedException 当前用户没有销售员身份
     */
    public static SalespersonIdentity getCurrentSalesperson() {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BadCredentialsException(HttpStatus.UNAUTHORIZED.getI18nCode());
        }

        SalespersonIdentity salesperson = currentUser.getSalespersonIdentity();
        if (salesperson == null) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        return salesperson;
    }


    /**
     * 获取当前登录代理
     * @author Mr.Muzhi
     * @since 2026/12/2 16:57
     * @return 当前代理身份，不为空
     * @throws BadCredentialsException 当前用户未登录
     * @throws AccessDeniedException 当前用户没有代理身份
     */
    public static AgentIdentity getCurrentAgent() {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BadCredentialsException(HttpStatus.UNAUTHORIZED.getI18nCode());
        }

        AgentIdentity agent = currentUser.getAgentIdentity();
        if (agent == null) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
        return agent;
    }


    /**
     * 密码加盐
     * @author Mr.Muzhi
     * @since 2026/4/23 18:21
     * @param username 用户名
     * @param password 密码
     * @return 加盐的密码
     */
    public static String passwordSaltAddition(String username, String password) {
        String content = username + "@" + password;
        return  DigestUtils.md5DigestAsHex(content.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 仅读取当前激活的角色，不能合并同一账号的其他角色权限。
     */
    public static DefaultRoleEnum currentRole() {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        return user == null ? null : DefaultRoleEnum.ofCode(user.getRoleCode());
    }

    /**
     * 财务操作还须通过对应接口的操作权限校验。
     */
    public static boolean isFinanceRole() {
        DefaultRoleEnum role = SecurityUtils.currentRole();
        return role == DefaultRoleEnum.FINANCE || role == DefaultRoleEnum.ADMIN || role == DefaultRoleEnum.SUPER_ADMIN;
    }

    /**
     * 判断当前激活身份是否直接持有指定权限码，不合并账号其他角色。
     */
    public static boolean hasAuthority(String authority) {
        UserPrincipal user = SecurityUtils.getCurrentUser();
        if (user == null || authority == null) {
            return false;
        }
        return user.getAuthorities().stream()
                .anyMatch(item -> authority.equals(item.getAuthority()));
    }

    /**
     * 拒绝以销售或代理身份执行审核、成本登记和完结。
     */
    public static void requireFinanceRole() {
        if (!SecurityUtils.isFinanceRole()) {
            throw new AccessDeniedException(HttpStatus.FORBIDDEN.getI18nCode());
        }
    }
}
