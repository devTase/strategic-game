#!/bin/sh
# Builds the game and installs it in the homelab: deploy/homelab.sh [commit]
# Without a commit it takes the files of this folder as they are now.
# The town stays, because it is on a volume of the cluster. The addresses are in
# ~/.config/hearth/homelab.env (homelab.env.example shows how), because the repository is public.
set -eu
. "${HEARTH_HOMELAB:-$HOME/.config/hearth/homelab.env}"
version=$(git rev-parse --short=12 "${1:-HEAD}^{commit}")
[ $# -gt 0 ] || version=$version-$(date +%Y%m%d%H%M%S)
image=$REGISTRY/hearth:$version
here=$(cd "$(dirname "$0")" && pwd)
cd "$here/.."
room=$(mktemp -d)
trap 'rm -rf "$room"' EXIT

# Runs a command as the user of the runners, who has Docker and kubectl.
runner() {
    ssh -o BatchMode=yes -i "$KEY" "$SERVER" "pct exec $CONTAINER -- su - runner -c '$1'"
}

if [ $# -gt 0 ]; then git archive "$version"; else tar -c pom.xml src; fi | tar -x -C "$room"
(cd "$room" && mvn -q -B -DskipTests package)
cp "$room/target/neon-rebellion.jar" "$here/Dockerfile" "$room/src/"
docker build --platform linux/amd64 -t "$image" "$room/src"
docker save "$image" | gzip >"$room/image.tar.gz"
runner "docker load" <"$room/image.tar.gz"
runner "docker push $image && docker rmi $image"
settings=$(shasum "$here/hearth.yaml" | cut -c 1-12)
sed "s|image: IMAGE|image: $image|; s|settings: SETTINGS|settings: \"$settings\"|; s|HOST_ADDRESS|$HOST|" "$here/hearth.yaml" >"$room/hearth.yaml"
runner "kubectl apply -f -" <"$room/hearth.yaml"
runner "kubectl -n hearth rollout status deploy/hearth --timeout=300s"
