#!/bin/sh
# Installs JobFinch as services of the current user (rootless Podman + systemd "quadlet").
# Run it from the repository folder:  sh deploy/install.sh
# It builds the image, copies the unit files and starts nothing until the env file exists.
set -eu
repo="$(cd "$(dirname "$0")/.." && pwd)"
config="$HOME/.config/jobfinch"

mkdir -p "$config/profiles" "$HOME/.config/containers/systemd" "$HOME/.config/systemd/user" "$HOME/.local/bin"
chmod 700 "$config"

# On a very small computer build the image elsewhere, load it with
#   podman save localhost/jobfinch:latest | ssh user@host podman load
# and run this script with JOBFINCH_SKIP_BUILD=1.
if [ "${JOBFINCH_SKIP_BUILD:-0}" = "1" ]; then
    podman image exists localhost/jobfinch:latest || { echo "No image localhost/jobfinch:latest: build or load it first"; exit 1; }
else
    echo "Building the image (a few minutes the first time)..."
    podman build -t localhost/jobfinch:latest -f "$repo/Containerfile" "$repo"
fi

cp "$repo"/deploy/quadlet/* "$HOME/.config/containers/systemd/"
cp "$repo"/deploy/systemd/* "$HOME/.config/systemd/user/"
install -m 755 "$repo/deploy/backup.sh" "$HOME/.local/bin/jobfinch-backup"
systemctl --user daemon-reload

if [ ! -f "$config/jobfinch.env" ] || [ ! -f "$config/sources.yml" ] || [ -z "$(ls "$config/profiles" 2>/dev/null)" ]; then
    echo
    echo "Files installed. Before the first start, create in $config:"
    echo "  jobfinch.env   (copy .env.example, fill it in, chmod 600)"
    echo "  sources.yml    (the feeds to read)"
    echo "  profiles/<user>.yml"
    echo "Then:  systemctl --user start jobfinch-app.service && systemctl --user enable --now jobfinch-backup.timer"
    exit 0
fi
# The app service is made from the quadlet file and starts at boot because of its [Install] part
# (it cannot be "enabled" by hand); the backup timer is a normal unit.
systemctl --user start jobfinch-app.service
systemctl --user enable --now jobfinch-backup.timer
echo "JobFinch started. Logs: journalctl --user -u jobfinch-app -f"
