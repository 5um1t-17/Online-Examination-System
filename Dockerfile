FROM maven:3.10-eclipse-temurin-17-noble AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM tomcat:10.1-jdk17-temurin-noble
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/target/online-exam-system.war /usr/local/tomcat/webapps/ROOT.war
COPY docker/start-tomcat.sh /usr/local/tomcat/bin/start-with-port.sh
RUN chmod +x /usr/local/tomcat/bin/start-with-port.sh
EXPOSE 8080
ENTRYPOINT ["/usr/local/tomcat/bin/start-with-port.sh"]
