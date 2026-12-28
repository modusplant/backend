FROM eclipse-temurin:21-jre
WORKDIR /workspace

# ffmpeg 라이브러리 install
RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg \
    && rm -rf /var/lib/apt/lists/*

COPY build/docker/modusplant-backend.jar modusplant-backend.jar

ENV TZ="Asia/Seoul"
EXPOSE 8080
LABEL maintainer="kodh10@gmail.com"

ENTRYPOINT ["java", "-jar", "modusplant-backend.jar"]