# Builds and tests SnipSnap; not meant for production use.
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -DskipTests package

# docker build --target test .
FROM build AS test
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp test

FROM eclipse-temurin:21-jdk AS runtime
ENV LANG=C.UTF-8 LC_ALL=C.UTF-8
WORKDIR /app
COPY --from=build /app/snipsnap/target/snipsnap.war ./
EXPOSE 8668
CMD ["java", "--enable-native-access=ALL-UNNAMED", "-jar", "snipsnap.war"]
