package com.muzhi.minierp.handler.json;

import com.alibaba.fastjson2.JSONWriter;
import com.alibaba.fastjson2.writer.ObjectWriter;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * <p>
 * 发放月持久化日期字段的 JSON 输出序列化器，对外统一输出 YYYY-MM。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
public class MonthDateJsonSerializer implements ObjectWriter<LocalDate> {

    @Override
    public void write(JSONWriter writer, Object object, Object fieldName, Type fieldType, long features) {
        if (object == null) {
            writer.writeNull();
            return;
        }
        LocalDate value = (LocalDate) object;
        writer.writeString(YearMonth.from(value).toString());
    }
}
