# Deploying the backend as a systemd service

Replaces the ad-hoc `nohup java -jar ... &` approach: once this is set up, the
ServiceNow credentials (and any other secret env vars) survive every future
deploy — no need to re-export them by hand each time.

## One-time setup on the server (via SSH)

1. **Create the secrets file.** This is the only place the ServiceNow password
   lives — it's not tracked in git and never will be:

   ```bash
   sudo mkdir -p /etc/rcpl-platform
   sudo tee /etc/rcpl-platform/servicenow.env > /dev/null <<'EOF'
   SERVICENOW_ENABLED=true
   SERVICENOW_INSTANCE_URL=https://dev378386.service-now.com
   SERVICENOW_USERNAME=admin
   SERVICENOW_PASSWORD=<the real ServiceNow password — never commit this file, it isn't tracked by git>
   EOF
   sudo chmod 600 /etc/rcpl-platform/servicenow.env
   sudo chown rcpl:rcpl /etc/rcpl-platform/servicenow.env
   ```

   Add any other env vars from `README.md`'s config table to this same file if
   you want those to persist too (e.g. `JWT_SECRET`, `CORS_ORIGINS`).

2. **Create a dedicated service user** (so the app doesn't run as root):

   ```bash
   sudo useradd -r -s /usr/sbin/nologin rcpl
   sudo mkdir -p /opt/rcpl-platform
   sudo chown rcpl:rcpl /opt/rcpl-platform
   ```

3. **Install the systemd unit:**

   ```bash
   sudo cp deploy/rcpl-platform.service /etc/systemd/system/rcpl-platform.service
   sudo systemctl daemon-reload
   sudo systemctl enable rcpl-platform
   ```

4. **Stop whatever is currently running the jar by hand** (the old `nohup`
   process from before this setup existed):

   ```bash
   ps aux | grep rcpl-platform
   kill <PID>
   ```

## Every deploy after that

```bash
# build the new jar (from wherever your deploy pulls the code)
mvn clean package
cp target/rcpl-platform-0.1.0.jar /opt/rcpl-platform/rcpl-platform-0.1.0.jar

# restart — systemd re-reads /etc/rcpl-platform/servicenow.env automatically,
# so ServiceNow stays enabled with no extra steps
sudo systemctl restart rcpl-platform
```

## Verify

```bash
sudo systemctl status rcpl-platform      # should show "active (running)"
curl -X POST http://localhost:8081/support/tickets \
  -H "Content-Type: application/json" \
  -d '{"name":"Test","email":"sarah@northstarbenefits.com","phone":"1","issueSummary":"test","scenario":"Forgot password","transcript":[{"role":"user","text":"hi"}]}'
# ticketNumber should be a real INC0010xxx, not LOCAL-*
```

To view logs: `sudo journalctl -u rcpl-platform -f`
