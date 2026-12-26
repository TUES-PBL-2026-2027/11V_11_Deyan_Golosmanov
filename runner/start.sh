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

read_deployer_token() {
    kubectl --context "$CONTEXT" -n "$NAMESPACE" get secret deployer-token -o jsonpath="{.data['$1']}" | base64 -d
}

# A kubeconfig with the limited "deployer" account, not with the admin account of the cluster.
deployer_kubeconfig() {
    cat <<EOF
apiVersion: v1
kind: Config
clusters:
  - name: sceneit
    cluster:
      server: $CLUSTER_URL
      certificate-authority-data: $(read_deployer_token 'ca\.crt' | base64 -w0)
users:
  - name: deployer
    user:
      token: $(read_deployer_token token)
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
docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
docker run -d --name "$CONTAINER" --network "$NETWORK" --restart unless-stopped \
    --cap-drop ALL --security-opt no-new-privileges --memory 1g "$CONTAINER"

# Secrets go through standard input, so they do not appear in the list of running processes.
deployer_kubeconfig | docker exec -i "$CONTAINER" bash -c 'umask 077; mkdir -p ~/.kube; cat > ~/.kube/config'
gh api -X POST "repos/$REPOSITORY/actions/runners/registration-token" --jq .token \
    | docker exec -i -e REPOSITORY="$REPOSITORY" "$CONTAINER" bash -c '
        read -r token
        ./config.sh --unattended --replace --name sceneit-laptop --labels sceneit \
            --url "https://github.com/$REPOSITORY" --token "$token"'

echo "The runner is started. Its log: docker logs -f $CONTAINER"
