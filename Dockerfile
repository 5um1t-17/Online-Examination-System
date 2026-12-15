FROM maven:3.10-eclipse-temurin-17-noble AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM tomcat:10.1-jdk17-temurin-noble
RUN rm -rf /usr/local/tomcat/webapps/*
RUN printf '\norg.apache.catalina.core.ContainerBase.[Catalina].[localhost].handlers = 2localhost.org.apache.juli.AsyncFileHandler, java.util.logging.ConsoleHandler\n' >> /usr/local/tomcat/conf/logging.properties
COPY --from=build /build/target/online-exam-system.war /usr/local/tomcat/webapps/ROOT.war
COPY docker/start-tomcat.sh /usr/local/tomcat/bin/start-with-port.sh
RUN chmod +x /usr/local/tomcat/bin/start-with-port.sh
EXPOSE 80
ENTRYPOINT ["/usr/local/tomcat/bin/start-with-port.sh"]
