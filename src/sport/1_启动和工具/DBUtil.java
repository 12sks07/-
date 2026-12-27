package sport;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * 数据库连接工具类。
 * 整个程序里只有这里写连接地址，换电脑只改下面三个常量。
 */
public class DBUtil {

    /** 连接地址：localhost 是本机，1433 是端口，databaseName 是库名 */
    public static final String URL =
            "jdbc:sqlserver://localhost:1433;databaseName=SportCheckinDB;"
            + "encrypt=false;trustServerCertificate=true";			//本地开发，关闭网络通信加密，防止证书报错

    /** 登录数据库的账号 */
    public static final String USER = "sa";

    /** 登录数据库的密码 */
    public static final String PASSWORD = "123456";

    // 静态代码块：类被加载时执行一次，用来注册 JDBC 驱动
    static {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            System.out.println("没找到 SQL Server 驱动，请检查 lib 目录下的 jar");
        }
    }

    /** 获取一个数据库连接，用完必须关掉 */
    public static Connection getConnection() throws Exception {  //getConnection自己写的
        return DriverManager.getConnection(URL, USER, PASSWORD);		//系统带的
    }

    /**
     * 关闭三个资源，顺序是：结果集 -> 语句 -> 连接。
     * 每个都判断是否为空，避免空指针。
     */
    public static void close(ResultSet rs, Statement st, Connection conn) {
        if (rs != null) {
            try { rs.close(); } catch (Exception e) { }
        }
        if (st != null) {
            try { st.close(); } catch (Exception e) { }
        }
        if (conn != null) {
            try { conn.close(); } catch (Exception e) { }
        }
    }
}
