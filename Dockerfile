# Ant is no longer part of the base image; fetch a fixed, verified version.
FROM busybox:1.37@sha256:5b0da975d434fb4475a57a353c505122dffbe8b066b7414a3a4391e20bc41028 AS ant
ADD https://archive.apache.org/dist/ant/binaries/apache-ant-1.9.16-bin.tar.gz /ant.tgz
RUN echo "8d542a7a636a491e76170148881b6f413f4564aad1ab034f426bd946be93382001862bd6c60865aa2b57b39b9633e0181fe8997dd6323123aaf76b410ec4a366  /ant.tgz" | sha512sum -c - \
 && tar xzf /ant.tgz && mv /apache-ant-1.9.16 /ant

# eclipse-temurin:8-jdk; Java 8 is the newest version that still accepts -source 1.5
FROM eclipse-temurin:8-jdk@sha256:79858ffa9e993df822562517e2503ad03efd1743288ebdeeb2ac198e17a522bc AS jdk
ENV APPPATH=/app LANG=C.UTF-8 LC_ALL=C.UTF-8
WORKDIR $APPPATH

FROM jdk AS build
COPY --from=ant /ant /opt/ant
ENV PATH="/opt/ant/bin:${PATH}" ANT_ARGS="-Dant.build.javac.source=1.5 -Dant.build.javac.target=1.5"
COPY . .
RUN ant clean all

# docker build --target test .
FROM build AS test
RUN ant test

FROM jdk AS runtime
COPY --from=build $APPPATH/lib ./lib
COPY --from=build $APPPATH/conf ./conf
EXPOSE 8574 8668
CMD ["sh", "-c", "exec java -Djava.awt.headless=true -cp \"$APPPATH/lib:$APPPATH/lib/*\" -server org.snipsnap.server.AppServer"]
