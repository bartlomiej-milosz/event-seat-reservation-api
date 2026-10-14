.DEFAULT_GOAL := help
.PHONY: help init db up down logs run sql demo fmt test verify

help: ## Show development commands
	@awk -F ':.*## ' '/^[a-z]+:.*## / { printf "  make %-8s %s\n", $$1, $$2 }' $(MAKEFILE_LIST)

init: .env ## Generate local settings once

.env:
	@./scripts/init-env.sh

db: .env ## Start Oracle and wait until ready
	docker compose up -d --wait db

up: .env ## Build and run Oracle and the API locally
	docker compose up -d --build --wait

down: .env ## Stop Compose and keep the database volume
	docker compose down

run: db ## Run the API with Maven on the host
	docker compose stop app
	./mvnw spring-boot:run

sql: db ## Open SQL*Plus as the application user
	docker compose exec db sh -c 'exec sqlplus -L "SPRING_APP/$$SPRING_APP_PASSWORD@//localhost:1521/FREEPDB1"'

demo: db ## Load two example events once after the first application start
	docker compose exec -T db sh -c 'exec sqlplus -s -L "SPRING_APP/$$SPRING_APP_PASSWORD@//localhost:1521/FREEPDB1"' < demo/boxing-night.sql

logs: .env ## Follow application logs
	docker compose logs --tail=100 -f app

fmt: ## Apply Google Java Format
	./mvnw spotless:apply

test: ## Run JUnit and Mockito unit tests
	./mvnw test

verify: ## Check formatting, package and run Oracle integration tests
	./mvnw verify
