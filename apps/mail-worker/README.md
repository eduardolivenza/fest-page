# mail-worker

Cloudflare Worker that emails contact form messages for the api. The K3s server can't send email itself (home IPs are
blocklisted), so the api calls this Worker over HTTPS and Cloudflare Email Service delivers the mail.

```
api (K3s) ──POST https://mailer.festdescans.com/send──▶ Worker ──send_email──▶ recipients' inboxes
           Authorization: Bearer <token>                         one email each, From web@festdescans.com,
           { to, replyTo, subject, text }                       Reply-To the customer
```

- The api builds the subject and text (`MailWorkerContactNotifier`); the Worker only checks the token, validates and sends.
- **Workers Free plan:** Cloudflare only delivers to **verified destination addresses**. Every email listed in the
  admin (Notificaciones) must also be verified in Cloudflare, or it gets `E_RECIPIENT_NOT_ALLOWED` (the api logs the code;
  the other recipients still get the email).
- Not part of ArgoCD: `.github/workflows/deploy-mail-worker.yml` deploys it when `apps/mail-worker/**` changes on
  main (or by hand from the Actions tab). The first deploy and the token are manual (below).

## First-time setup

All in the Cloudflare dashboard of the account that owns `festdescans.com`, then the terminal.

1. **Email Routing:** Email Service → Email Routing → onboard `festdescans.com`. It adds MX, SPF and DKIM records
   to the zone (no other mail provider uses the domain today, so nothing conflicts).
2. **Destination addresses:** in Email Routing, add every address that will be listed in the admin. Each one gets a
   verification email; click the link.
3. **Email Sending:** Email Service → Email Sending → onboard `festdescans.com` (adds records on `cf-bounce.` and a
   DMARC record). The sender `web@festdescans.com` must belong to an onboarded domain.
4. **Deploy** (from the repo root; `wrangler login` opens a browser once):
   ```bash
   pnpm --filter @festpage/mail-worker exec wrangler login
   pnpm --filter @festpage/mail-worker run deploy
   ```
   This creates the Worker and the `mailer.festdescans.com` DNS record. Until the token exists it answers 401 to everything.
5. **Token** (shared by the Worker and the api; don't paste it anywhere else):
   ```bash
    TOKEN=$(openssl rand -hex 32)
    printf %s "$TOKEN" | pnpm --filter @festpage/mail-worker exec wrangler secret put API_TOKEN
    kubectl create secret generic fest-descans-api-mail-worker -n fest-descans --from-literal=MAIL_WORKER_TOKEN="$TOKEN" --dry-run=client -o yaml | kubeseal -o yaml > helm/api/templates/sealed-mail-worker.yaml
    unset TOKEN
   ```
   (Leading spaces keep the lines out of the shell history.) Commit `sealed-mail-worker.yaml` in a PR; after the merge
   ArgoCD restarts the api with the token.
6. **Smoke test** (replace the address with a verified one; the token is read back from the cluster):
   ```bash
   curl -s -X POST https://mailer.festdescans.com/send \
     -H "Authorization: Bearer $(kubectl -n fest-descans get secret fest-descans-api-mail-worker -o jsonpath='{.data.MAIL_WORKER_TOKEN}' | base64 -d)" \
     -H 'Content-Type: application/json' \
     -d '{"to":["you@example.com"],"subject":"Prueba mail Worker","text":"Hola"}'
   # {"sent":["you@example.com"],"failed":[]}
   ```

## Automatic deploys (GitHub Actions)

`deploy-mail-worker.yml` runs typecheck + tests, then `wrangler deploy`. It needs two repository secrets
(GitHub → Settings → Secrets and variables → Actions):

- `CLOUDFLARE_API_TOKEN`: Cloudflare dashboard → My Profile → API Tokens → Create Token → template
  **Edit Cloudflare Workers**; limit *Account Resources* to this account and *Zone Resources* to `festdescans.com`.
- `CLOUDFLARE_ACCOUNT_ID`: Workers & Pages overview, right column.

Deploys don't touch the Worker's `API_TOKEN` secret (Cloudflare keeps it across deploys), so CI never sees it.

## Rotating the token

Repeat step 5 (new value for both), commit the new SealedSecret. Between `wrangler secret put` and the api restart,
emails fail with 401 (messages are still stored in the admin).

## Local development

```bash
echo 'API_TOKEN=local-dev-token-0123456789abcdef0123' > apps/mail-worker/.dev.vars   # git-ignored
pnpm --filter @festpage/mail-worker dev                                            # http://localhost:8787
```
Point the api at it with `MAIL_WORKER_URL=http://localhost:8787` and `MAIL_WORKER_TOKEN=<same value>`.
`wrangler dev` simulates the `send_email` binding locally (nothing is delivered).

Tests: `pnpm --filter @festpage/mail-worker test` (plain Node, fake `EMAIL` binding).
