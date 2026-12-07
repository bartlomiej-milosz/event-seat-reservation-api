# Deploy the catalog API on a Linux VM

```text
HTTPS client → Caddy → Spring API → Oracle Free
                         ↑             ↑
                  runtime secret   Flyway job (schema owner)
```

Caddy serves the read-only catalog over HTTPS. Both backend networks are internal. The API has one Oracle credential and the Flyway job has its own. Docker manages bounded service logs. This setup targets a single VM and allows a short interruption when the API container is replaced.

## Start a release

Use a Linux VM with Docker Engine, Docker Compose v2, Git, OpenSSL and curl. Allow disk space and memory for Oracle Free, the application and image builds. Use a user authorized to administer Docker. Docker access is equivalent to root access on the VM. The Flyway CLI image uses `linux/amd64`, so use an amd64 VM or enable x86-64 emulation on an ARM host.

From the repository root, for the first deployment:

```sh
release=$(git rev-parse --short HEAD)
docker build --pull --tag "event-seat-reservation-api:$release" .
cp deploy/.env.example deploy/.env
```

Set `APP_IMAGE` in `deploy/.env` to the tag you built, or to a registry image by digest. Keep the migration SQL in the checkout at the same release as the application image. The defaults bind Caddy to `127.0.0.1:8443` and issue a certificate for `localhost` using a local CA.

```sh
deploy/scripts/ops.sh init
deploy/scripts/ops.sh up
root_ca=$(mktemp)
deploy/scripts/ops.sh ca > "$root_ca"
deploy/scripts/smoke.sh https://localhost:8443 "$root_ca"
deploy/scripts/ops.sh grants
```

Keep the CA certificate in a trusted location outside the checkout after the check. For access from your workstation, forward the port through your SSH session with `ssh -L 8443:127.0.0.1:8443 operator@vm`. Verify the forwarded endpoint against the exported Caddy CA. For a public read-only demo, set `HTTPS_BIND` to the intended interface, `HTTPS_PORT=443`, `SITE_ADDRESS=https://your-domain.example` and `TLS_ISSUER=acme`. Configure DNS and inbound TCP/443 at the VM or provider firewall before starting Caddy. Use the system trust store for the public certificate. [Caddy HTTPS](https://caddyserver.com/docs/automatic-https)

Published Docker ports have their own packet-filtering rules. Keep the API and Oracle unpublished, and enforce any restriction on the public proxy at the provider or upstream firewall. The default loopback binding is suitable for private access. [Docker packet filtering](https://docs.docker.com/engine/network/packet-filtering-firewalls/)

`deploy/scripts/ops.sh init` generates three files in `deploy/.secrets/`. The parent directory is host-owner-only and the files are readable by the assigned container users. Each service mounts only its assigned credentials. Oracle initializes the passwords on first use of its volume. Preserve the files with the database, and change the corresponding Oracle accounts when rotating passwords. Back up the credentials securely and separately from the dump.

Use `deploy/scripts/ops.sh seed` once on a fresh demo database after `up`. This loads the sample data as the schema owner. `deploy/scripts/ops.sh compose down` stops the stack and keeps its volumes.

## Release and rollback

1. Record the current image tag or digest and keep it available. Export the schema before changing it.
2. Build or pull the new image, select it in `deploy/.env`, and run `deploy/scripts/ops.sh up`. Flyway validates the existing history and applies pending migrations before the API is replaced.
3. Run `deploy/scripts/smoke.sh` with the deployment URL and its CA if needed. Run `deploy/scripts/ops.sh grants` and check `deploy/scripts/ops.sh compose logs --tail=80 app proxy`.
4. To revert the API to a schema-compatible image, put the previous image in `deploy/.env`, run `deploy/scripts/ops.sh rollback`, then repeat the checks. The command replaces the API container and leaves Oracle data and migration history in place. Plan a forward migration or a separate restore when an older release requires an incompatible schema.

The deployment uses Flyway's shared V1 and V2 migrations plus a deployment-only V3. V3 reserves that number across both locations. Number the next shared migration V4 or later. If a feature needs additional grants in deployment, include them in a new versioned migration.

## Recover the Oracle schema

Keep exports outside the live volume and copy them to separate encrypted storage. The Data Pump dump is a logical snapshot of the `FLYWAY_APP` schema, including the Flyway history and catalog data. Oracle users and the runtime logon trigger are created by the fresh stack bootstrap. The restore moves identity generators past the highest restored positive ID. Tables with only negative demo IDs keep their initial positive generator.

```sh
install -d -m 700 deploy/backups
deploy/scripts/ops.sh backup deploy/backups/catalog.dmp
sha256sum deploy/backups/catalog.dmp
```

Use a new project and a free local port for the restore. The import checks that the target schema is empty. Choose an image and migration checkout compatible with the backed-up database, then run:

```sh
export COMPOSE_PROJECT_NAME=event-seat-restore
export HTTPS_PORT=18444
time deploy/scripts/ops.sh restore deploy/backups/catalog.dmp
deploy/scripts/ops.sh up
restore_ca=$(mktemp)
deploy/scripts/ops.sh ca > "$restore_ca"
deploy/scripts/smoke.sh https://localhost:18444 "$restore_ca"
deploy/scripts/ops.sh grants
curl --fail --cacert "$restore_ca" https://localhost:18444/api/events
```

Compare the catalog and sample seat availability with the source instance. Record the elapsed import time and the time when the restored API started serving requests. Shut down the drill with `deploy/scripts/ops.sh compose down`. Remove its volumes only after confirming the isolated project name and that its data is disposable.

## Host access and MFA on Ubuntu

Use Ubuntu Server with OpenSSH, UFW and unattended security updates. Check the update timer with `systemctl status apt-daily-upgrade.timer`. Open only the SSH port from the management network and, for an intentional public demo, the HTTPS port at the upstream firewall. For the private demo, add the management SSH rule before enabling UFW, substituting your actual CIDR:

```sh
sudo ufw default deny incoming
management_cidr=192.0.2.0/24 # Replace with your network.
sudo ufw allow from "$management_cidr" to any port 22 proto tcp
sudo ufw enable
sudo ufw status verbose
```

Keep an active admin session and VM console access while configuring authentication.

1. Create the `reservation-operators` group, add the administrators, and verify an SSH key for each. Install `libpam-google-authenticator` and enroll a TOTP token per administrator with `google-authenticator`. Keep recovery codes offline.
2. In `/etc/pam.d/sshd`, replace the `@include common-auth` authentication line with `auth required pam_google_authenticator.so`. Keep the account and session rules. Install [`host/60-event-seat-ssh.conf`](host/60-event-seat-ssh.conf) as an OpenSSH drop-in.
3. Validate with `sudo sshd -t`. Inspect the effective settings with `sudo sshd -T` and check for conflicting earlier drop-ins. Reload with `sudo systemctl reload ssh.service`. From a second session, verify that a valid key requires the TOTP code and that key plus TOTP works before closing the original session.
4. To revoke access, remove the administrator from `reservation-operators`, remove the key and close any existing sessions. Check the next login attempt in `journalctl -u ssh.service`.

[Ubuntu SSH MFA](https://ubuntu.com/os/docs/latest/how-to/security/ssh/two-factor-authentication-with-totp-or-hotp/) · [Ubuntu security updates](https://ubuntu.com/server/docs/how-to/software/automatic-updates/)

## Health checks and incident drill

To check the private HTTPS endpoint every minute on the VM, copy its public CA certificate to `/etc/ssl/certs/event-seat-root.pem` with mode `0644`. Copy [`host/event-seat-health.conf`](host/event-seat-health.conf) to `/etc/event-seat-health.conf`, adjust the URL and CA as needed, and install the two `event-seat-health.*` unit files in `/etc/systemd/system/`. Enable the timer with `sudo systemctl enable --now event-seat-health.timer`. A failing check produces a failed service and an error in the host journal. Review it with `systemctl status event-seat-health.service` and `journalctl -u event-seat-health.service`.

In the isolated deployment, stop `app` with `deploy/scripts/ops.sh compose stop app`, issue a normal HTTPS `GET /api/events`, and check the response and Caddy access log. Start the app with `deploy/scripts/ops.sh compose up -d --wait app` and repeat the smoke check. For a rejected catalog write, send `POST /api/events` and look for `405` in the proxy's JSON log. Use `deploy/scripts/ops.sh compose logs --since 10m proxy app db` and `journalctl -u ssh.service --since '10 minutes ago'` to collect the relevant records.

## Review image findings

Run `deploy/scripts/scan-image.sh IMAGE` after building the release. GitHub Actions also reports HIGH and CRITICAL findings in its job summary. The scanner uses a pinned Trivy image and reads a saved copy of the application image. A failed scanner fails the step. Findings are reported for triage.

Record the scan date, image digest, component, finding ID, installed version and vendor fix status. If a fix applies, update the affected component, rebuild, and rerun the scan and smoke test. Use `docker build --pull --no-cache` when refreshing inherited Ubuntu packages and `TRIVY_SEVERITY=MEDIUM,HIGH,CRITICAL` to include medium-severity findings. Save the before/after result or document the reason for deferring the finding. [Trivy vulnerability scanning](https://trivy.dev/docs/latest/scanner/vulnerability/)
