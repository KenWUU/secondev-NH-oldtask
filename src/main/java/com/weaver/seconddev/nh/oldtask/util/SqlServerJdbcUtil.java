package com.weaver.seconddev.nh.oldtask.util;



import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/**
 * 仅 JDBC：纯 Java，无 Kotlin。
 * 内网自签证书：默认 trustServerCertificate=true；生产请改 false 并导入 CA。
 */
public final class SqlServerJdbcUtil {

    static {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final String jdbcUrl;
    private final String user;
    private final String password;

    /** host + 端口 + 库名；开发默认信任服务器证书 */
    public SqlServerJdbcUtil(String host, int port, String database, String user, String password) {
        this(host, port, database, user, password, true);
    }

    public SqlServerJdbcUtil(
            String host,
            int port,
            String database,
            String user,
            String password,
            boolean trustServerCertificate
    ) {
        this.jdbcUrl = String.format(
                "jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=true;trustServerCertificate=%s",
                Objects.requireNonNull(host, "host"),
                port,
                Objects.requireNonNull(database, "database"),
                trustServerCertificate
        );
        this.user = Objects.requireNonNull(user, "user");
        this.password = password;
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, user, password);
    }
}