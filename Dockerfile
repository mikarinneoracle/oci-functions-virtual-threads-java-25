# Java 25 from Oracle Container Registry.
# Pull may require: docker login container-registry.oracle.com (and accept license in the OCR UI).

# Stage 1: Build FDK native lib (fnunixsocket) for current arch
FROM container-registry.oracle.com/java/jdk:25.0.2 AS native-stage
WORKDIR /fdk-native
RUN dnf install -y cmake gcc make && dnf clean all && rm -rf /var/cache/dnf
COPY fdk-native/ .
RUN mkdir -p build && cd build && \
  cmake .. && make && \
  cp libfnunixsocket.so .. && cd .. && rm -rf build
# Place .so in arch-named dir (x86_64 -> amd64, aarch64 -> arm64) for entrypoint
RUN ARCH=$(uname -m); \
  if [ "$ARCH" = "x86_64" ]; then mkdir -p amd64 && cp libfnunixsocket.so amd64/; \
  else mkdir -p arm64 && cp libfnunixsocket.so arm64/; fi

# Stage 2: Java 25 + Maven build
FROM container-registry.oracle.com/java/jdk:25.0.2 AS build-stage
WORKDIR /function
ENV MAVEN_OPTS="-Dhttp.proxyHost= -Dhttp.proxyPort= -Dhttps.proxyHost= -Dhttps.proxyPort= -Dhttp.nonProxyHosts= -Dmaven.repo.local=/usr/share/maven/ref/repository"
RUN dnf install -y maven && dnf clean all && rm -rf /var/cache/dnf
ADD pom.xml /function/pom.xml
RUN mvn package dependency:copy-dependencies -DincludeScope=runtime -DskipTests=true -Dmdep.prependGroupId=true -DoutputDirectory=target --fail-never
ADD src /function/src
RUN mvn package -DskipTests=true

# Run stage: Java 25 runtime (Oracle Container Registry)
FROM container-registry.oracle.com/java/jdk:25.0.2
WORKDIR /function

COPY --from=build-stage /function/target/*.jar /function/app/
# Copy built native lib (one of amd64 or arm64 exists per build arch)
COPY --from=native-stage /fdk-native /tmp/fdk-native
RUN mkdir -p /function/native/amd64 /function/native/arm64 && \
  [ -f /tmp/fdk-native/amd64/libfnunixsocket.so ] && cp /tmp/fdk-native/amd64/libfnunixsocket.so /function/native/amd64/ || true; \
  [ -f /tmp/fdk-native/arm64/libfnunixsocket.so ] && cp /tmp/fdk-native/arm64/libfnunixsocket.so /function/native/arm64/ || true; \
  rm -rf /tmp/fdk-native
COPY entrypoint.sh /function/entrypoint.sh
RUN chmod +x /function/entrypoint.sh

ENV FN_FORMAT=http-stream
ENTRYPOINT ["/function/entrypoint.sh"]
CMD ["com.example.fn.HelloFunction::handleRequest"]
