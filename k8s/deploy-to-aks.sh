#!/usr/bin/env bash
set -euo pipefail

# ============================================================
# Environment variables — edit these before running
# ============================================================
RESOURCE_GROUP="bbenz-pipelines-to-production-rg"
LOCATION="eastus"
AKS_CLUSTER_NAME="order-service-aks"
ACR_NAME="orderserviceacr"          # must be globally unique, lowercase, no dashes
IMAGE_NAME="order-service"
IMAGE_TAG="latest"
NODE_COUNT=2
NODE_VM_SIZE="Standard_D2s_v3"     # az vm list-sizes -l $LOCATION -o table
K8S_VERSION="1.35"                  # az aks get-versions -l $LOCATION -o table

# ============================================================
# Derived values (no edits needed)
# ============================================================
ACR_LOGIN_SERVER="${ACR_NAME}.azurecr.io"
FULL_IMAGE="${ACR_LOGIN_SERVER}/${IMAGE_NAME}:${IMAGE_TAG}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

echo "==> Configuration"
echo "    Resource Group : ${RESOURCE_GROUP}"
echo "    Location       : ${LOCATION}"
echo "    AKS Cluster    : ${AKS_CLUSTER_NAME}"
echo "    ACR            : ${ACR_LOGIN_SERVER}"
echo "    Image          : ${FULL_IMAGE}"
echo ""

# ── 1. Create Resource Group ────────────────────────────────
echo "==> Creating resource group '${RESOURCE_GROUP}' in '${LOCATION}'..."
az group create \
  --name "${RESOURCE_GROUP}" \
  --location "${LOCATION}" \
  --output none

# ── 2. Create Azure Container Registry ──────────────────────
if az acr show --name "${ACR_NAME}" --resource-group "${RESOURCE_GROUP}" &> /dev/null; then
  echo "==> ACR '${ACR_NAME}' already exists, skipping creation."
else
  echo "==> Creating ACR '${ACR_NAME}'..."
  az acr create \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${ACR_NAME}" \
    --sku Basic \
    --output none
fi

# ── 3. Build and push the Docker image ──────────────────────
# Check if the image already exists in ACR; skip build if it does
if az acr manifest list-metadata "${ACR_NAME}.azurecr.io/${IMAGE_NAME}" \
     --registry "${ACR_NAME}" --query "[?tags[?@=='${IMAGE_TAG}']]" -o tsv 2>/dev/null | grep -q .; then
  echo "==> Image '${FULL_IMAGE}' already exists in ACR, skipping build."
else
  echo "==> Building and pushing image to ACR..."
  pushd "${PROJECT_ROOT}" > /dev/null
  az acr build \
    --registry "${ACR_NAME}" \
    --image "${IMAGE_NAME}:${IMAGE_TAG}" \
    .
  popd > /dev/null
fi

# ── 4. Create AKS cluster ──────────────────────────────────
if az aks show --resource-group "${RESOURCE_GROUP}" --name "${AKS_CLUSTER_NAME}" &> /dev/null; then
  echo "==> AKS cluster '${AKS_CLUSTER_NAME}' already exists, skipping creation."
else
  echo "==> Creating AKS cluster '${AKS_CLUSTER_NAME}'..."
  az aks create \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${AKS_CLUSTER_NAME}" \
    --node-count "${NODE_COUNT}" \
    --node-vm-size "${NODE_VM_SIZE}" \
    --kubernetes-version "${K8S_VERSION}" \
    --attach-acr "${ACR_NAME}" \
    --generate-ssh-keys \
    --output none
fi

# ── 5. Install kubectl (if not already installed) ──────────
if ! command -v kubectl &> /dev/null; then
  echo "==> Installing kubectl..."
  # Install the Linux binary directly (az aks install-cli installs .exe in WSL)
  curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
  chmod +x kubectl
  sudo mv kubectl /usr/local/bin/kubectl
  echo "==> kubectl installed to /usr/local/bin/kubectl"
fi

# ── 6. Get AKS credentials ─────────────────────────────────
echo "==> Fetching AKS credentials..."
az aks get-credentials \
  --resource-group "${RESOURCE_GROUP}" \
  --name "${AKS_CLUSTER_NAME}" \
  --overwrite-existing

# ── 6. Update image reference in deployment manifest ───────
echo "==> Patching deployment.yaml with image '${FULL_IMAGE}'..."
sed -i "s|<your-acr>.azurecr.io/order-service:latest|${FULL_IMAGE}|g" \
  "${SCRIPT_DIR}/deployment.yaml"

# ── 7. Apply Kubernetes manifests ───────────────────────────
echo "==> Applying Kubernetes manifests..."
kubectl apply -f "${SCRIPT_DIR}/deployment.yaml"
kubectl apply -f "${SCRIPT_DIR}/service.yaml"
kubectl apply -f "${SCRIPT_DIR}/hpa.yaml"

# ── 8. Wait for rollout ────────────────────────────────────
echo "==> Waiting for deployment rollout..."
kubectl rollout status deployment/order-service --timeout=120s

# ── 9. Show status ─────────────────────────────────────────
echo ""
echo "==> Deployment complete!"
echo ""
kubectl get pods -l app=order-service
echo ""
kubectl get svc order-service

# ── 10. Expose service with a public IP ─────────────────────
echo ""
echo "==> Exposing service via LoadBalancer..."
kubectl patch svc order-service -p '{"spec":{"type":"LoadBalancer"}}' 2>/dev/null || true

echo "==> Waiting for external IP (this may take 1-2 minutes)..."
EXTERNAL_IP=""
for i in {1..60}; do
  EXTERNAL_IP=$(kubectl get svc order-service -o jsonpath='{.status.loadBalancer.ingress[0].ip}' 2>/dev/null || true)
  if [[ -n "${EXTERNAL_IP}" ]]; then
    break
  fi
  sleep 5
done

if [[ -n "${EXTERNAL_IP}" ]]; then
  echo ""
  echo "==> Service is live at: http://${EXTERNAL_IP}"
  echo ""
  echo "Try these commands:"
  echo "  curl http://${EXTERNAL_IP}/api/orders"
  echo "  curl -X POST http://${EXTERNAL_IP}/api/orders -H 'Content-Type: application/json' -d '{\"customerName\":\"Alice\",\"product\":\"Widget\",\"quantity\":3,\"totalPrice\":29.97}'"
  echo "  curl \"http://${EXTERNAL_IP}/api/orders/search?name=alice\""
  echo "  curl http://${EXTERNAL_IP}/actuator/health/readiness"
else
  echo ""
  echo "==> External IP not yet assigned. Check status with:"
  echo "  kubectl get svc order-service --watch"
fi
echo ""
echo "To tear down all resources:"
echo "  az group delete --name ${RESOURCE_GROUP} --yes --no-wait"
