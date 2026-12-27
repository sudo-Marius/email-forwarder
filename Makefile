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

.PHONY: queue-policy

queue-policy:
	docker compose exec rabbitmq rabbitmqctl set_policy mailrelay-dlx '^mailrelay[.]delivery$$' '{"dead-letter-exchange":"","dead-letter-routing-key":"mailrelay.delivery.failed"}' --apply-to queues

.PHONY: run-delivery

run-delivery:
	MAILRELAY_DELIVERY_ENABLED=true ./mvnw spring-boot:run

.PHONY: enable-replay

enable-replay:
	docker compose exec rabbitmq rabbitmq-plugins enable rabbitmq_shovel rabbitmq_shovel_management