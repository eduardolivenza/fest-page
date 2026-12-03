---
name: arch-mobile
description: FestPage phone specification — what "works on a phone" means for apps/web and apps/admin (360 px wide, nothing off-screen or cut off, every action reachable, menus), the layout patterns that satisfy it, and the Playwright phone-layout check (e2e/, `pnpm e2e`, PR check) that enforces it. Use when adding or changing any page or component in web or admin, or when the phone-layout check fails.
---

# FestPage on phones

Edu and the shop staff use the back office from their phones, and most visitors open the public site on one.
**Every page of `apps/web` and `apps/admin` must work at 360 px wide.** Desktop is the enhancement, not the
other way round.

## The specification

At a 360 × 780 viewport (a small, common Android; anything that fits it fits bigger phones):

1. **No sideways page scroll.** `document.documentElement.scrollWidth` ≤ the screen width.
2. **Nothing sticks out of the screen**, unless it is inside a container the user can scroll sideways
   (`overflow-x-auto`) on purpose.
3. **No control is cut off.** A link, button or field inside an `overflow-hidden` parent must fit that parent
   (a clipped "Elimin" button is a bug even if the page doesn't scroll).
4. **Every action is reachable.** Anything you can do on desktop you can do on the phone: navigation (the admin
   sidebar becomes the **☰ Menú** button in the header), row actions (Editar/Eliminar), form buttons.
5. **Long real data still fits.** Long emails, product names and messages wrap; they never push buttons off-screen.
   Test with long values, not "a@b.c".
6. **Touch targets** are at least ~32 px high (`py-2`/`h-8` or bigger); destructive buttons are not glued to others.

## Patterns that satisfy it

- **Mobile first with Tailwind:** write the phone layout without a prefix, add `sm:`/`md:`/`lg:` for wider
  screens. `grid gap-4 sm:grid-cols-2`, not `grid-cols-2`, for anything with text or inputs.
- **Rows with an action:** `flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between`; the text side gets
  `min-w-0` so it can shrink, the button side `shrink-0`.
- **Long strings:** `break-all` for emails/URLs, `break-words` for free text, `truncate` only when the full value
  is shown elsewhere.
- **Tables:** avoid them for editable rows (SizesEditor uses a CSS grid of `w-full min-w-0` inputs). For lists,
  hide secondary columns on phones (`hidden sm:table-cell`) and wrap the table in `overflow-x-auto`, never
  `overflow-hidden` (that clips silently).
- **Fixed widths:** no `w-24`/`w-[400px]` on things inside forms or cards on phones; use `w-full min-w-0` or a
  `sm:` width.
- **Spacing:** cards `p-4 sm:p-6`, page `p-4 md:p-6` (admin layout).
- **Button groups** in small tiles: `flex flex-wrap gap-1`.
- **Navigation:** the admin sidebar is `hidden md:flex`; the phone header has the **☰ Menú** toggle
  (`aria-expanded`, `aria-controls="mobile-menu"`) that shows the same links and closes after navigating. A new
  admin section is added to `NAV` in `dashboard/layout.tsx` once and appears in both.

## The automated check (`e2e/`)

Playwright workspace package `@festpage/e2e`. It starts the **built** web (`:3000`) and admin (`:3002`) with
`next start`, opens every page at 360 px in Google Chrome (`channel: 'chrome'`, no browser download; GitHub's
ubuntu runners have Chrome) and mocks the whole API with long fixture values: browser calls with `page.route`, and
the web app's server-side calls (it renders products on the server) through a small HTTP mock that the global setup
starts (`tests/mock-api-server.ts`, given to web as `API_INTERNAL_URL`). Both answer from `apiAnswer()` in `support.ts`.

```bash
pnpm --filter "./apps/*" run build    # the check runs the production build
pnpm e2e                              # all phone checks (≈10 s)
pnpm --filter @festpage/e2e exec playwright test admin   # only the admin ones
pnpm --filter @festpage/e2e exec playwright show-report  # after a failure (screenshots + trace)
```

- `e2e/tests/support.ts`: `mockApi(page)` (fixtures for every endpoint the apps call), `loginAdmin(page)` (puts a
  token in `localStorage`), `expectFitsPhone(page)` (rules 1–3 above; the failure lists each offending element
  and by how many px).
- `e2e/tests/web.phone.spec.ts` / `admin.phone.spec.ts`: one "fits a phone" test per page (web: every page in
  Catalan and under `/es`), the web language switch, plus the admin menu and reachability tests. `web.seo.spec.ts`: the raw HTML (what a crawler without JavaScript reads) has the products,
  the JSON-LD and the FAQ in each language, hreflang/canonical, `/ca` redirects, 404s, sitemap and `llms.txt`.
- **A new page gets a line in the `PAGES` list** of its spec (and its API calls a branch in `apiAnswer`). A new
  component with actions gets an assertion that the action is `toBeInViewport()`.
- CI: step **Phone layout** in `pr-checks.yml` (job "Checks", after Build); on failure the HTML report with
  screenshots is uploaded as the `phone-layout-report` artifact.
- The check catches layout, not looks. After a visible change, also look at it: take a screenshot in a test
  (`page.screenshot({ path, fullPage: true })`) or open the dev server in the browser's device mode at 360 px.

## When the check fails

Read the message: `table "Nombre…" spans 17..585px on a 360px screen` names the element and how far it goes;
`button "Eliminar" is cut off by its container (25px)` names a clipped control. Fix the layout with the patterns
above; never loosen `expectFitsPhone`, widen the viewport or drop a page from the list to make it pass.
