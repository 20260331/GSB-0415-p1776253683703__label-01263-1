FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-11 AS build
WORKDIR /app

# Use a stable mirror in container builds to avoid TLS/handshake issues with Maven Central.
RUN mkdir -p /root/.m2
RUN printf '%s\n' \
'<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0 https://maven.apache.org/xsd/settings-1.0.0.xsd">' \
'  <mirrors>' \
'    <mirror>' \
'      <id>aliyunmaven</id>' \
'      <name>Aliyun Maven Mirror</name>' \
'      <url>https://maven.aliyun.com/repository/public</url>' \
'      <mirrorOf>*</mirrorOf>' \
'    </mirror>' \
'  </mirrors>' \
'</settings>' > /root/.m2/settings.xml

COPY pom.xml .
COPY src ./src
RUN mvn -s /root/.m2/settings.xml clean package -DskipTests -B -U

FROM --platform=$TARGETPLATFORM eclipse-temurin:11-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS="-Xms256m -Xmx512m -Duser.timezone=Asia/Shanghai"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
