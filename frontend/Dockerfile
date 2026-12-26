FROM nginxinc/nginx-unprivileged:1.30.6-alpine

# Makes the base image export the container's DNS server as NGINX_LOCAL_RESOLVERS for the template below.
ENV NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1

# In Kubernetes this must be the full service name, for example api.default.svc.cluster.local,
# because nginx does not use the DNS search list that makes short names work there.
ENV API_HOST=api

# The base image fills in the variables and writes the result to /etc/nginx/conf.d/default.conf.
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY public /usr/share/nginx/html

EXPOSE 8080
