.PHONY: run test check format build clean

run:
	./mvnw spring-boot:run

test:
	./mvnw test

check:
	./mvnw clean verify

format:
	./mvnw spotless:apply

build:
	./mvnw clean package

clean:
	./mvnw clean

.PHONY: up down

up:
	docker compose up -d

down:
	docker compose down