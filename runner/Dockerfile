# The GitHub Actions runner that deploys to the local cluster. It lives in a container without access to the
# files of the computer, because the repository is public.
FROM ubuntu:24.04

ARG RUNNER_VERSION=2.339.1
ARG KUBECTL_VERSION=v1.35.5

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates curl git \
    && rm -rf /var/lib/apt/lists/*

RUN curl -fsSLo /usr/local/bin/kubectl "https://dl.k8s.io/release/${KUBECTL_VERSION}/bin/linux/amd64/kubectl" \
    && chmod 755 /usr/local/bin/kubectl

WORKDIR /runner
RUN useradd --uid 1001 --home-dir /runner runner \
    && curl -fsSL "https://github.com/actions/runner/releases/download/v${RUNNER_VERSION}/actions-runner-linux-x64-${RUNNER_VERSION}.tar.gz" \
        | tar -xz \
    && ./bin/installdependencies.sh \
    && rm -rf /var/lib/apt/lists/* \
    && chown -R runner:runner /runner

USER 1001
# start.sh registers the runner first; until then the container waits.
CMD ["bash", "-c", "until [ -f .runner ]; do sleep 1; done; exec ./run.sh"]
