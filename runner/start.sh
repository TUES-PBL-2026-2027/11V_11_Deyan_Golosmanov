#!/usr/bin/env bash
# Starts the GitHub Actions runner in a container and connects it to the repository and the local cluster.
# Needs: a running cluster, and "gh auth login" as an admin of the repository.
set -euo pipefail

REPOSITORY="TUES-PBL-2026-2027/11V_11_Deyan_Golosmanov"
CONTAINER="sceneit-runner"
NETWORK="k3d-sceneit"
CONTEXT="k3d-sceneit"
CLUSTER_URL="https://k3d-sceneit-server-0:6443"
NAMESPACE="sceneit"

cd "$(dirname "$0")"

# The values come encoded in base64.
read_deployer_secret() {
    kubectl --context "$CONTEXT" -n "$NAMESPACE" get secret deployer-token -o jsonpath="{.data['$1']}"
}

# Prints a kubeconfig with the given certificate and token. They belong to the limited "deployer" account, not to
# the admin account of the cluster.
deployer_kubeconfig() {
    cat <<EOF
apiVersion: v1
kind: Config
clusters:
  - name: sceneit
    cluster:
      server: $CLUSTER_URL
      certificate-authority-data: $1
users:
  - name: deployer
    user:
      token: $2
contexts:
  - name: sceneit
    context:
      cluster: sceneit
      user: deployer
      namespace: $NAMESPACE
current-context: sceneit
EOF
}

docker build -t "$CONTAINER" .

# In a new cluster it takes a moment until Kubernetes creates the token.
kubectl --context "$CONTEXT" -n "$NAMESPACE" wait --for=jsonpath='{.data.token}' secret/deployer-token --timeout=60s

# Everything is read before the old runner is removed, so a problem here leaves it running.
certificate="$(read_deployer_secret 'ca\.crt')"
token="$(read_deployer_secret token | base64 -d)"
registration_token="$(gh api -X POST "repos/$REPOSITORY/actions/runners/registration-token" --jq .token)"

docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
docker run -d --name "$CONTAINER" --network "$NETWORK" --restart unless-stopped \
    --cap-drop ALL --security-opt no-new-privileges --memory 1g "$CONTAINER"

# Secrets go through standard input, so they do not appear in the list of running processes.
docker exec -i "$CONTAINER" bash -c 'umask 077; mkdir -p ~/.kube; cat > ~/.kube/config' \
    <<<"$(deployer_kubeconfig "$certificate" "$token")"
docker exec -i -e REPOSITORY="$REPOSITORY" "$CONTAINER" bash -c '
    read -r token
    ./config.sh --unattended --replace --name sceneit-laptop --labels sceneit \
        --url "https://github.com/$REPOSITORY" --token "$token" && touch .registered' <<<"$registration_token"

echo "The runner is started. Its log: docker logs -f $CONTAINER"
