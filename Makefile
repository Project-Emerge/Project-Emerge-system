.PHONY: bootstrap test build compose-config up up-core up-simulator up-collektive down logs ps \
	vision-all vision-server vision-client vision-gui

CORE_SERVICES := dashboard aggregate-runtime neighborhood-system mosquitto
SIMULATOR_SERVICES := $(CORE_SERVICES) simulator
COLLEKTIVE_SERVICES := dashboard collektive-runtime neighborhood-system mosquitto vision

bootstrap:
	npm ci

test:
	npm test
	cd apps/aggregate-runtime && sbt test

build:
	npm run build
	cd apps/aggregate-runtime && sbt assembly

compose-config:
	docker compose config --quiet

up:
	docker compose stop collektive-runtime
	docker compose up --build -d

# Everything except vision: pairs with the distributed vision-server/vision-client.
up-core:
	docker compose stop vision collektive-runtime
	docker compose up --build -d $(CORE_SERVICES)

up-simulator:
	docker compose stop vision collektive-runtime
	docker compose --profile simulator up --build -d $(SIMULATOR_SERVICES)

# Real robots with the Collektive runtime in place of aggregate-runtime: the two
# drive the same /motors topics, so the other one (and the simulator) is stopped first.
up-collektive:
	docker compose --profile simulator stop aggregate-runtime simulator
	docker compose --profile collektive up --build -d $(COLLEKTIVE_SERVICES)

# Every profile plus every camera node started with `make vision-client`.
down:
	docker compose --profile distributed --profile simulator --profile collektive down --remove-orphans
	for project in $$(docker compose ls -aq --filter name=vision-node-); do \
		docker compose -f apps/vision/compose.node.yaml -p $$project down; \
	done

logs:
	docker compose logs --follow

ps:
	docker compose ps

# VisionSystem: the complete targets (and CAMERA/MQTT_HOST variables) are in
# apps/vision/Makefile; these are shortcuts from the root.
vision-all:
	$(MAKE) -C apps/vision all

vision-server:
	$(MAKE) -C apps/vision server

vision-client:
	$(MAKE) -C apps/vision client $(if $(CAMERA),CAMERA=$(CAMERA)) $(if $(MQTT_HOST),MQTT_HOST=$(MQTT_HOST))

vision-gui:
	$(MAKE) -C apps/vision gui
