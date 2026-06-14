# Local HTTPS With Nginx

This local setup mirrors the production entry point:

```text
https://localhost
  -> nginx
  -> /                 Vite frontend dev server
  -> /api/*            Spring Boot backend
  -> /oauth2/*         Spring Security OAuth2
  -> /login/oauth2/*   Spring Security OAuth2 callback
```

## Option A. Self-Signed Local Certificate

```bash
sh scripts/create-local-cert.sh
```

The generated files are ignored by Git:

```text
nginx/ssl/localhost.crt
nginx/ssl/localhost.key
```

## 2. Use HTTPS OAuth Values

For local HTTPS testing, use these values in `.env`:

```properties
KAKAO_REDIRECT_URI=https://localhost/login/oauth2/code/kakao
FRONTEND_AUTH_SUCCESS_URL=https://localhost
FRONTEND_AUTH_FAILURE_URL=https://localhost/login?error=oauth
JWT_COOKIE_SECURE=true
```

The same redirect URI must be registered in the Kakao developer console:

```text
https://localhost/login/oauth2/code/kakao
```

## 3. Run Services

Run backend and frontend on the host:

```bash
cd backend
./gradlew :drumlink-api:bootRun
```

```bash
cd frontend
npm run dev -- --host 0.0.0.0
```

Run nginx and postgres:

```bash
docker compose up -d postgres nginx
```

Open:

```text
https://localhost
```

Because the certificate is self-signed, the browser will show a local certificate warning.

## Option B. Let's Encrypt For Local Development

Let's Encrypt cannot issue certificates for `localhost` or private-only names.
Use a real domain or subdomain that you control, then map it to your local
machine.

Example domain:

```text
local.drumlink.example.com
```

Issue a certificate with DNS-01 validation:

```bash
DOMAIN=local.drumlink.example.com EMAIL=you@example.com sh scripts/issue-letsencrypt-local-cert.sh
```

Certbot will print a DNS TXT record that must be added to your DNS provider.
After validation succeeds, the script installs the certificate here:

```text
nginx/ssl/localhost.crt
nginx/ssl/localhost.key
```

Map the domain to your local machine:

```bash
sudo sh -c 'echo "127.0.0.1 local.drumlink.example.com" >> /etc/hosts'
```

Use these values in `.env`:

```properties
KAKAO_REDIRECT_URI=https://local.drumlink.example.com/login/oauth2/code/kakao
FRONTEND_AUTH_SUCCESS_URL=https://local.drumlink.example.com
FRONTEND_AUTH_FAILURE_URL=https://local.drumlink.example.com/login?error=oauth
JWT_COOKIE_SECURE=true
```

Register the same redirect URI in the Kakao developer console:

```text
https://local.drumlink.example.com/login/oauth2/code/kakao
```

Then open:

```text
https://local.drumlink.example.com
```
