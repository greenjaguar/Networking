#!/bin/bash
# Starts the Networking server and/or desktop clients.
#   ./run.sh          server + one client
#   ./run.sh two      server + two clients, to try a student and a professional side by side
#   ./run.sh server   server only
#   ./run.sh client   one client (for a server that is already running)
cd "$(dirname "$0")"
./mvnw -q compile || exit 1

server_running() {
    curl -s --max-time 2 http://localhost:8080/api/health | grep -q ok
}

start_server() {
    if server_running; then
        echo "A Networking server is already running, so using that one."
        return
    fi
    ./mvnw -q exec:java@server &
    SERVER=$!
    # Stop only the server this script started, when the script exits.
    trap "kill $SERVER 2>/dev/null" EXIT
    until server_running; do
        kill -0 $SERVER 2>/dev/null || exit 1 # the server failed to start; its error is shown above
        sleep 0.5
    done
}

case "$1" in
    "") start_server; ./mvnw -q exec:java ;;
    two) start_server; ./mvnw -q exec:java & ./mvnw -q exec:java; wait ;;
    server) ./mvnw -q exec:java@server ;;
    client) ./mvnw -q exec:java ;;
    *) echo "Usage: ./run.sh [two | server | client]" ;;
esac
