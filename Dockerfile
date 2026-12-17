FROM eclipse-temurin:21-jdk AS build
WORKDIR /src

COPY Main.java ThreadPool.java ThreadPoolTest.java ./
RUN javac -encoding UTF-8 -d /classes *.java


FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /classes/ ./

USER 10001:10001
ENTRYPOINT ["java", "-cp", "/app"]
CMD ["Main"]
