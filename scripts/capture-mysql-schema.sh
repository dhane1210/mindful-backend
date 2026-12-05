#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 2 ]]; then
    echo "Usage: bash scripts/capture-mysql-schema.sh COMPOSE_PROJECT DATABASE" >&2
    exit 2
fi

docker compose -p "$1" exec -T mysql sh -c '
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot         --no-data --no-tablespaces --skip-comments --skip-add-drop-table         --ignore-table="$1.flyway_schema_history" "$1"
' sh "$2" | sed -E '/^\) ENGINE=/s/ AUTO_INCREMENT=[0-9]+//'
