include .env
export

K8S_OVERLAY := k8s/overlays/local
K8S_OVERLAY_MONITORING := k8s/overlays/local/monitoring
K8S_SECRET_ENV := $(K8S_OVERLAY)/.common-secret.env
K8S_SECRET_TEMPLATE := $(K8S_OVERLAY)/.example.common-secret.env

.PHONY: install building monitoring collector deploy uninstall

install: building collector monitoring deploy

generate-secret:
	@printf 'POSTGRES_USER=%s\nPOSTGRES_PASSWORD=%s\nREDIS_PASSWORD=%s\n' \
		'$(POSTGRES_USER)' \
		'$(POSTGRES_PASSWORD)' \
		'$(REDIS_PASSWORD)' > "$(K8S_SECRET_ENV)"

building:
	docker build -t torin/guiservice:1.0 services/gui
	docker build -t torin/reactorservice:1.0 services/reactor
	docker build -t torin/managerservice:1.0 services/managerservice
	docker build -t torin/telegramservice:1.0 services/telegramservice
	docker build -t torin/writerservice:1.0 services/writerservice

monitoring:
	helm repo add prometheus-community https://prometheus-community.github.io/helm-charts --force-update
	helm repo add grafana https://grafana.github.io/helm-charts --force-update
	helm repo add grafana-community https://grafana-community.github.io/helm-charts --force-update
	helm repo update
	kubectl create namespace monitoring --dry-run=client -o yaml | kubectl apply -f -
	helm upgrade --install monitoring prometheus-community/kube-prometheus-stack \
		-n monitoring \
		-f $(K8S_OVERLAY_MONITORING)/monitoring-values.yaml \
		--wait
	helm upgrade --install tempo grafana-community/tempo \
		-n monitoring \
		-f $(K8S_OVERLAY_MONITORING)/tempo-values.yaml \
		--wait
	helm upgrade --install loki grafana-community/loki \
		-n monitoring \
		-f $(K8S_OVERLAY_MONITORING)/loki-values.yaml \
		--wait
	helm upgrade --install alloy grafana/alloy \
		-n monitoring \
		-f $(K8S_OVERLAY_MONITORING)/alloy-values.yaml \
		--wait

collector:
	helm repo add open-telemetry https://open-telemetry.github.io/opentelemetry-helm-charts --force-update
	helm repo update
	kubectl create namespace torin --dry-run=client -o yaml | kubectl apply -f -
	helm upgrade --install otel-collector open-telemetry/opentelemetry-collector \
		-n torin \
		-f $(K8S_OVERLAY_MONITORING)/otel-collector-values.yaml \
		--wait

deploy:
	@set -eu; \
	trap 'rm -f "$(K8S_SECRET_ENV)"' EXIT; \
	$(MAKE) generate-secret; \
	kubectl apply -k "$(K8S_OVERLAY)"

uninstall:
	@set -eu; \
	trap 'rm -f "$(K8S_SECRET_ENV)"' EXIT; \
	$(MAKE) generate-secret; \
	kubectl delete -k "$(K8S_OVERLAY)" --ignore-not-found

	-helm uninstall otel-collector -n torin
	-helm uninstall monitoring -n monitoring
	-helm uninstall tempo -n monitoring
	-helm uninstall loki -n monitoring
	-helm uninstall alloy -n monitoring
	
	-docker rmi torin/guiservice:1.0 torin/managerservice:1.0 torin/telegramservice:1.0 torin/writerservice:1.0 torin/reactorservice:1.0