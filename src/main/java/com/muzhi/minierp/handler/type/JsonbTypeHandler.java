package com.muzhi.minierp.handler.type;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.baomidou.mybatisplus.extension.handlers.Fastjson2TypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;
import org.postgresql.util.PGobject;

import java.lang.reflect.Field;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * <p>
 * PostgreSQL JSONB 与 Java 对象的映射，保留字段泛型信息和 JSON 空值。
 * </p>
 *
 * @author Mr.Muzhi
 * @since 2026-12-02
 */
@MappedJdbcTypes(JdbcType.OTHER)
@MappedTypes(Object.class)
public class JsonbTypeHandler extends Fastjson2TypeHandler {

    /**
     * 按属性类型初始化映射。
     *
     * @param type 属性类型
     */
    public JsonbTypeHandler(Class<?> type) {
        super(type);
    }

    /**
     * 按属性字段初始化映射，保留集合等参数化类型的信息。
     *
     * @param type 属性原始类型
     * @param field 属性字段
     */
    public JsonbTypeHandler(Class<?> type, Field field) {
        super(type, field);
    }

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, Object value, JdbcType type) throws SQLException {
        String json = this.toJson(value);
        PGobject jsonb = new PGobject();
        jsonb.setType("jsonb");
        jsonb.setValue(json);
        statement.setObject(index, jsonb);
    }

    @Override
    public String toJson(Object value) {
        return JSON.toJSONString(value, JSONWriter.Feature.WriteNulls);
    }
}
