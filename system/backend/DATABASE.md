# AgriManage 数据库说明

## 本地启动命令
set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests

## MySQL 连接
- Host: localhost:3306
- DB: agri_manage
- User: agri / agri123456
- Root: root / chengzhang521

## Flyway 状态
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT * FROM flyway_schema_history ORDER BY installed_rank;"

## 重启数据排查
1. 启动日志显示 profile=local-mysql
2. jdbc:mysql://localhost:3306/agri_manage
3. ddl-auto=none
4. 无 DROP/TRUNCATE/CLEAN

## 修复校验失败
DELETE FROM flyway_schema_history WHERE success=0;
