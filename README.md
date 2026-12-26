# SceneIt

SceneIt is a social web app for friends who love movies and shows. Users can:

- search movies and shows from TMDB
- log what they watched or want to watch, with a rating from 1 to 10 and a comment
- add friends, follow what they watch and comment on it
- get recommendations based on friends with similar taste, public ratings and favourite genres, each with
  its reasons

This is a school project (TUES PBL 2026/2027). It has three parts, each in its own container: web
pages in plain HTML, CSS and JavaScript served by nginx, a REST API in Java 21 and Spring Boot 3.5, and a
PostgreSQL 16 database.

## Run it

You need Git, Docker with Docker Compose, and a free TMDB API key (the "API Key" on
<https://www.themoviedb.org/settings/api>).

1. Get the code and create your settings file:

   ```bash
   git clone https://github.com/TUES-PBL-2026-2027/11V_11_Deyan_Golosmanov.git sceneit
   cd sceneit
   cp .env.example .env
   ```

2. Open `.env`, set `DB_PASSWORD` to a password of your choice and `TMDB_API_KEY` to your key. If another
   PostgreSQL already uses port 5432 on your computer, also change `DB_PORT`, for example to 55432.

3. Build and start everything:

   ```bash
   docker compose up --build
   ```

4. Open <http://localhost:3000> and create an account.

   If the page says that SceneIt is not available, the API is still starting. This command shows whether it is
   ready; it should answer `{"status":"ok","app":"SceneIt"}`:

   ```bash
   curl localhost:8080/api/health
   ```

Stop it with `Ctrl+C` or `docker compose down`. The data stays in the `pgdata` volume. The database tables are
created and changed by Flyway migrations every time the API starts.

All passwords and keys come from environment variables. The real `.env` is in `.gitignore` and must never be
committed.

### Try the API with curl

`-c` saves the login cookie and `-b` sends it back:

```bash
curl -X POST localhost:8080/api/users -H "Content-Type: application/json" \
  -d '{"username":"ana","email":"ana@example.com","password":"choose-a-password"}'
curl -c cookies.txt -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"ana","password":"choose-a-password"}'
curl -b cookies.txt "localhost:8080/api/search?query=inception"
curl -b cookies.txt -X POST localhost:8080/api/logs -H "Content-Type: application/json" \
  -d '{"tmdbId":27205,"type":"MOVIE","status":"WATCHED","rating":9,"comment":"Great"}'
curl -b cookies.txt localhost:8080/api/recommendations
```

## Test it

You need JDK 21 or newer and Maven 3.8 or newer. The tests need no database, Docker or API key; Maven only
needs internet the first time, to download the libraries.

```bash
mvn test
```

GitHub Actions runs the same command on every push to `main` and every pull request.

## Run it in Kubernetes

The manifests are in `k8s/`. They run in [k3d](https://k3d.io), a small Kubernetes (k3s) inside Docker. You need
Docker, `k3d` and `kubectl`.

1. Create the cluster and what it needs only once: the namespace, the volume and the account of the pipeline.

   ```bash
   docker volume create sceneit-k8s-data
   K3D_FIX_DNS=0 k3d cluster create --config k8s/k3d-config.yaml
   kubectl apply -f k8s/setup/namespace.yaml
   kubectl apply -f k8s/setup
   ```

   `K3D_FIX_DNS=0` lets the cluster use the DNS servers from `k8s/resolv.conf`.

2. Copy the example of the Secret:

   ```bash
   cp k8s/secret.example.yaml k8s/secret.yaml
   ```

   Open `k8s/secret.yaml`, set a database password and your TMDB key, and only then apply it:

   ```bash
   kubectl apply -f k8s/secret.yaml
   ```

   `k8s/secret.yaml` is in `.gitignore`. PostgreSQL uses the password only when it creates the database, so
   changing it later in this file is not enough.

3. Build the images, copy them into the cluster and start SceneIt:

   ```bash
   docker build -t ghcr.io/tues-pbl-2026-2027/sceneit-api:latest .
   docker build -t ghcr.io/tues-pbl-2026-2027/sceneit-frontend:latest frontend
   k3d image import -c sceneit ghcr.io/tues-pbl-2026-2027/sceneit-api:latest \
     ghcr.io/tues-pbl-2026-2027/sceneit-frontend:latest
   kubectl config set-context --current --namespace=sceneit
   kubectl apply -k k8s
   kubectl rollout status deployment/api
   ```

4. Open <http://localhost:30080>.

| File | What it creates |
| --- | --- |
| `config.yaml` | ConfigMap with the settings that are not secret |
| `postgres.yaml` | StatefulSet, ClusterIP Service and PersistentVolumeClaim of the database |
| `api.yaml` | Deployment and ClusterIP Service of the API |
| `frontend.yaml` | Deployment with 2 copies and NodePort Service of the web pages |
| `setup/postgres-volume.yaml` | PersistentVolume. The files are in the Docker volume `sceneit-k8s-data` |
| `k3d-config.yaml`, `resolv.conf` | The local cluster and its DNS servers |
| `setup/deployer.yaml` | Account of the pipeline, with only the rights it needs |

Useful commands:

```bash
kubectl get pods                      # what is running
kubectl describe pod db-0             # details and events of one pod
kubectl logs deployment/api           # log of the API
kubectl delete pod db-0               # Kubernetes starts a new database pod with the same data
```

## CI/CD

```mermaid
flowchart LR
    push[git push] --> test[test<br/>mvn test]
    test --> images[images<br/>build and push to ghcr.io]
    images --> deploy[deploy<br/>kubectl apply and rolling update]
```

`.github/workflows/ci.yml` runs on every push to `main`. Each step starts only if the previous one passed.

1. **test** runs the unit tests.
2. **images** builds the API and the frontend and pushes them to GitHub Container Registry. The tag is the commit
   SHA, so it is always clear which code is running.
3. **deploy** gives the cluster a short-lived login for the private images and applies the manifests with them. The old pods stop only after the new ones are ready, so a
   broken version never replaces a working one.

Pull requests run only the tests.

To go back to an older version, open its run in the Actions tab and choose "Re-run all jobs", or push a
`git revert`. `kubectl rollout undo` works only while the old image is still in the cluster, because the login for
the private images ends together with the pipeline run.

The first two jobs run on GitHub's computers. **deploy** runs on a self-hosted runner next to the local cluster. The
runner is a container that cannot see the files of the computer. Start it after the cluster, with the
[GitHub CLI](https://cli.github.com) logged in as an admin of the repository. It needs Linux on an x86-64 processor:

```bash
./runner/start.sh
```

## API

Every endpoint needs a login, except the ones marked "public". The current user always comes from the session.

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/health` | Shows that the API is running (public) |
| POST | `/api/users` | Registers a user: `username`, `email`, `password` (public) |
| GET | `/api/users/me` | The logged-in user |
| POST | `/api/auth/login` | Logs in: `username`, `password` (public) |
| POST | `/api/auth/logout` | Logs out |
| GET | `/api/search?query=` | Searches movies and shows |
| GET | `/api/titles/{type}/{tmdbId}` | One title (`type` is `MOVIE` or `SHOW`): description, pictures, my log and what my friends thought |
| POST | `/api/logs` | Logs a title: `tmdbId`, `type` (`MOVIE`, `SHOW`), `status` (`WATCHED`, `WATCHLIST`), optional `rating`, `watchedAt`, `comment`. Logging a title again updates its log |
| GET | `/api/logs` | My logs, last changed first |
| PUT | `/api/logs/{id}` | Replaces `status`, `rating`, `watchedAt` and `comment` of my log |
| DELETE | `/api/logs/{id}` | Deletes my log |
| POST | `/api/friends/requests` | Sends a friend request: `username` |
| GET | `/api/friends/requests/incoming` | Requests waiting for my answer |
| GET | `/api/friends/requests/outgoing` | My requests waiting for an answer |
| POST | `/api/friends/requests/{id}/accept` | Accepts a request sent to me |
| POST | `/api/friends/requests/{id}/decline` | Declines a request sent to me |
| GET | `/api/friends` | My friends |
| DELETE | `/api/friends/{username}` | Removes a friend |
| GET | `/api/friends/{username}/logs?page=0` | What one friend watched, 20 per page |
| GET | `/api/feed?page=0` | What all my friends watched, last changed first, 20 per page |
| GET | `/api/logs/{id}/comments` | Comments on my log or a friend's log |
| POST | `/api/logs/{id}/comments` | Adds a comment: `text` |
| DELETE | `/api/comments/{id}` | Deletes my comment |
| GET | `/api/recommendations` | Up to 20 titles, each with `media`, a `score` from 0 to 1 and `reasons` |

Errors come back as `{"error": "..."}` with 400 for invalid input, 401 without a login, 404 when something does
not exist or is not yours to see, 409 for conflicts and 503 when TMDB is unavailable.

## Architecture

```mermaid
flowchart TD
    browser[Browser] --> nginx[frontend<br/>nginx with the web pages]
    nginx -- /api --> security[security<br/>login and sessions]
    security --> controller
    controller[controller<br/>HTTP and JSON] --> service[service<br/>business rules]
    service --> engine[recommendation<br/>RecommendationEngine, Scorer]
    service --> repository[repository<br/>interfaces]
    service --> catalog[catalog<br/>MediaCatalog interface]
    persistence[persistence<br/>JDBC and SQL] -. implements .-> repository
    tmdb[TmdbMediaCatalog] -. implements .-> catalog
    persistence --> db[(PostgreSQL)]
    tmdb --> api[TMDB API]
```

Services know only interfaces, so they never see SQL or TMDB's JSON. Tests replace the database and TMDB with
simple in-memory versions.

The Java code is in `src/main/java/bg/tues/sceneit/`:

| Package | Responsibility |
| --- | --- |
| `controller` | REST endpoints, request and response formats, errors to status codes |
| `service` | Business rules, one job per service |
| `domain` | `Media` with `Movie` and `Show`, `WatchLog`, `Rating`, `Friendship`, `Comment`, `User`. Objects that break a rule cannot be created |
| `recommendation` | The recommendation maths, in plain Java |
| `repository` | Storage interfaces |
| `persistence` | PostgreSQL implementations, the only place with SQL |
| `catalog` | `MediaCatalog` interface and its TMDB implementation |
| `security` | Login, sessions, password hashing |
| `config` | Shared beans such as the clock |

## Recommendations

Candidates are the titles friends rated plus TMDB's suggestions for the user's 3 best rated titles, counting only
ratings of 6 or more. A user without such ratings, or for whom TMDB has no suggestions, gets popular titles. Titles the user already logged are never recommended.

Each candidate gets up to three opinions, each with a score from 0 to 1 and a weight:

1. **Friends.** Two people have similar taste if their ratings for the same titles are close. A friend's opinion
   counts more the closer the taste is and the more titles both rated. The more trusted friends rated a title, the
   higher the weight (up to 0.6).
2. **Public.** The TMDB rating, where a title with few votes is pulled towards 6.5, a typical TMDB rating, so that
   one 10/10 vote does not beat thousands of 8.5 votes. Weight 0.3.
3. **Genres.** Whether the user rates the genres of the title above or below their own average. Genres the
   user never rated count as neutral. Weight 0.2.

The final score is the weighted average of the opinions that exist. A new user has only the public one.

| Value | Formula |
| --- | --- |
| Similarity | `1 - averageDifference / 9` |
| Trust, for `n` shared titles | `similarity * n / (n + 5)` |
| Friend score | `(sum(trust * rating) / sum(trust) - 1) / 9`, weight `0.6 * T / (T + 1)` with `T = sum(trust)` |
| Public score | `(v / (v + 500) * R + 500 / (v + 500) * 6.5) / 10`, for TMDB rating `R` and `v` votes |
| Genre score | `0.5 + offset / 6`, where `offset` averages `(genreAverage - myAverage) * n / (n + 3)` over the genres |
| Final score | `sum(weight * score) / sum(weight)` |

All numbers are in `ScoringConstants`.

## Design patterns

**Adapter: `catalog/TmdbMediaCatalog`**

- *Problem:* TMDB has its own JSON, with different field names for movies and shows, genres as numbers and its
  own errors. Spread through the code, every change at TMDB would break many classes.
- *Why it fits:* `TmdbMediaCatalog` turns TMDB's answers into our `Movie` and `Show` objects behind the
  `MediaCatalog` interface. Another source needs only a new implementation, and tests use `FakeMediaCatalog`.
- *Where:* `MediaCatalog`, `TmdbMediaCatalog`, `TmdbTitleMapper`; used by `MediaSearchService`,
  `WatchLogService` and `CatalogSuggestions`.

**Strategy: `recommendation/Scorer`**

- *Problem:* there are several independent ways to judge a title, and more may come. In one class they would be a
  long method that has to change for every new idea.
- *Why it fits:* each way is its own `Scorer`. `RecommendationEngine` gets a list of them and only combines the
  results. A new scorer is a new class; the engine stays the same.
- *Where:* `Scorer`, `FriendScorer`, `PublicScorer`, `GenreScorer`, `RecommendationEngine`.

Data access also goes through repository interfaces (`repository`, implemented in `persistence`).

## Credits

Movie and show data comes from [TMDB](https://www.themoviedb.org/).
This product uses the TMDB API but is not endorsed or certified by TMDB.
