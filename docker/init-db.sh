#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE DATABASE users_db;
    CREATE DATABASE incidents_db;
    CREATE DATABASE chatbot_db;
    CREATE DATABASE analytics_db;
    CREATE DATABASE keycloak_db;

    GRANT ALL PRIVILEGES ON DATABASE users_db TO incidents_user;
    GRANT ALL PRIVILEGES ON DATABASE incidents_db TO incidents_user;
    GRANT ALL PRIVILEGES ON DATABASE chatbot_db TO incidents_user;
    GRANT ALL PRIVILEGES ON DATABASE analytics_db TO incidents_user;
    GRANT ALL PRIVILEGES ON DATABASE keycloak_db TO incidents_user;
EOSQL
