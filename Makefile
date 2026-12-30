.DEFAULT_GOAL := up

.env:
	cp .env.example .env

up: .env
	docker compose up --build -d

down:
	docker compose down

logs:
	docker compose logs -f

fclean:
	docker compose down -v

re: fclean up

.PHONY: up down fclean re logs
