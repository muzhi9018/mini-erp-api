package com.muzhi.minierp.handler.json;

import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.reader.ObjectReader;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * <p>
 * 发放月历史快照的 JSON 反序列化器，兼容新的 YYYY-MM 与已存量的 YYYY-MM-DD 月首日。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-18
 */
public class MonthDateJsonDeserializer implements ObjectReader<LocalDate> {

    @Override
    public LocalDate readObject(JSONReader reader, Type fieldType, Object fieldName, long features) {
        if (reader.nextIfNull()) {
            return null;
        }
        String value = reader.readString();
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() == 7) {
            return YearMonth.parse(value).atDay(1);
        }
        return LocalDate.parse(value);
    }
}
