# 使用OpenJDK 17作为基础镜像
FROM openjdk:17-slim

# 设置工作目录
WORKDIR /app

# 设置时区为中国时间
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 复制jar文件到容器
COPY sky-server/target/sky-server-*.jar app.jar

# 创建配置文件目录
RUN mkdir -p /app/config

# 复制配置文件
COPY sky-server/src/main/resources/application.yml /app/config/
COPY sky-server/src/main/resources/application-prod.yml /app/config/

# 创建日志目录
RUN mkdir -p /app/logs

# 创建支付证书目录（如果需要）
RUN mkdir -p /app/pay

# 暴露8080端口
EXPOSE 8080

# 设置JVM参数和启动命令
ENTRYPOINT ["java", \
    "-Xms512m", \
    "-Xmx1024m", \
    "-XX:+UseG1GC", \
    "-XX:MaxGCPauseMillis=200", \
    "-Dspring.profiles.active=prod", \
    "-Dspring.config.location=classpath:/application.yml,/app/config/", \
    "-Dfile.encoding=UTF-8", \
    "-jar", \
    "/app/app.jar"]
