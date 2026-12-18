package com.muzhi.minierp.i18n;

import com.muzhi.minierp.enums.HttpStatus;
import com.muzhi.minierp.enums.SysLocale;
import com.muzhi.minierp.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import java.text.MessageFormat;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class I18nHelper {

    private final MessageSource messageSource;

    private final LocaleResolver localeResolver;

    public String getMessage(HttpStatus status, HttpServletRequest request) {
        return this.getMessage(status.getI18nCode(), status.getReasonPhrase(), request);
    }

    public String getMessage(HttpStatus status, Locale locale) {
        return this.getMessage(status.getI18nCode(), status.getReasonPhrase(), locale);
    }

    public String getMessage(String code, String defaultMessage, HttpServletRequest request) {
        return this.getMessage(code, defaultMessage, localeResolver.resolveLocale(request));
    }

    public String getMessage(String code, String defaultMessage, Locale locale) {
        return this.getMessage(code, null, defaultMessage, locale);
    }

    /**
     * 按指定语言环境解析带参数的国际化消息，编码为空或缺失时按参数格式化默认文案。
     */
    public String getMessage(String code, Object[] args, String defaultMessage, Locale locale) {
        Locale targetLocale = locale == null ? SysLocale.defaultLocale() : locale;
        Object[] safeArgs = args == null ? new Object[0] : args;
        if (code == null) {
            return this.formatFallback(defaultMessage, safeArgs, targetLocale);
        }
        return messageSource.getMessage(code, safeArgs, defaultMessage, targetLocale);
    }

    public String getMessage(BusinessException businessException, HttpServletRequest request) {
        return this.getMessage(businessException, localeResolver.resolveLocale(request));
    }

    /**
     * 按当前上下文语言环境解析业务异常消息；无请求上下文时回退至系统默认语言。
     */
    public String getMessage(BusinessException businessException) {
        return this.getMessage(businessException, I18nContext.getCurrentLocale().getLocale());
    }

    /**
     * 按指定语言环境解析业务异常消息并代入动态参数；幂等重放已格式化文案时不回退为原始占位符。
     */
    public String getMessage(BusinessException businessException, Locale locale) {
        if (businessException == null) {
            return null;
        }
        String i18nCode = businessException.getI18nCode();
        Object[] args = businessException.getI18nArgs();
        String fallback = businessException.getMessage();
        Locale targetLocale = locale == null ? SysLocale.defaultLocale() : locale;
        if (i18nCode == null) {
            return this.formatFallback(fallback, args, targetLocale);
        }
        String resolved = messageSource.getMessage(i18nCode, args, fallback, targetLocale);
        if (args.length == 0 && resolved != null && resolved.contains("{0}")
                && fallback != null && !fallback.contains("{0}")) {
            return fallback;
        }
        return resolved;
    }

    private String formatFallback(String fallback, Object[] args, Locale locale) {
        if (fallback == null || args == null || args.length == 0 || fallback.indexOf('{') < 0) {
            return fallback;
        }
        try {
            MessageFormat format = new MessageFormat(fallback, locale);
            return format.format(args);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

}
