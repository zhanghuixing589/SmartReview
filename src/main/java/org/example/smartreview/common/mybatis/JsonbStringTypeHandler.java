package org.example.smartreview.common.mybatis;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

/**
 * 中文注释：JsonbStringTypeHandler 属于MyBatis 类型处理模块，作为后端应用的一部分，提供本模块的基础类型或启动入口。
 */
public class JsonbStringTypeHandler extends BaseTypeHandler<String> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        try {
            Object jsonObject = Class.forName("org.postgresql.util.PGobject").getDeclaredConstructor().newInstance();
            jsonObject.getClass().getMethod("setType", String.class).invoke(jsonObject, "jsonb");
            jsonObject.getClass().getMethod("setValue", String.class).invoke(jsonObject, parameter);
            ps.setObject(i, jsonObject);
        } catch (ReflectiveOperationException e) {
            ps.setString(i, parameter);
        }
    }

    @Override
    public String getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return stringValue(rs.getObject(columnName));
    }

    @Override
    public String getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return stringValue(rs.getObject(columnIndex));
    }

    @Override
    public String getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return stringValue(cs.getObject(columnIndex));
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }
}
