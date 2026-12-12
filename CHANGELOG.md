# Changelog

What changes from one release to the next, for whoever runs JobWarden: new features, changed behaviour, fixes, and
what to do when upgrading. The release notes on GitHub list the pull requests as well.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Add to *Unreleased* with each change;
a release renames it to its version and date.

## 1.1.3 - 2026-12-12

### Added

- **Interview prep**, a page to practise answering, question by question. Start a prep for an HR interview, with the 26
  classic questions and what each wants to hear; for a technical topic, e.g. Java and Spring Boot, typed or picked from
  your CV's skills and common technologies, whose questions the AI Assistant writes; or for one of your jobs, with its
  interview brief's questions too (**Practise the questions** under the brief). Write your answers as you'd say them,
  saved as you type, with how long they take to say, in up to six versions. Ask the AI Assistant for a draft from your
  CV and story bank, a review of a version, which version to use, or more questions: it does them all at once, and its
  versions go beside yours, never over them. Or talk a question through in Claude or Codex. In all eight languages.
- **Study and quizzes** on an Interview prep. Type the topics you want to learn, or pick from what's suggested: the
  AI Assistant's ideas, what your CV lacks for the job, and what's worth knowing on each technology the job mentions.
  The AI Assistant writes each one up, the most needed first, with notes, the key points to say, and where to learn
  more, from the official docs to courses on Coursera, Udemy or edX, free or paid; or it plans the whole study for you.
  Then **Quiz me on this**: a multiple-choice test, taken a question at a time (the keys 1 to 9 choose), its options
  shuffled each time, with why each answer is right, a score at the end, passed from 70%, and **Quiz me on my
  mistakes** to go over what you missed. The prep shows how ready you are, from the questions, topics and quizzes, in
  a bar that stays at the top as you scroll.

### Changed

- A job's **Interview prep** card is now called **Interview brief**, so it isn't mistaken for the new page.
- Text between backticks shows as code, e.g. `max.poll.interval.ms`, in a job's description as in study notes.

### Upgrading

- Four database migrations (V13 to V16) run as the new version starts: nothing to do. They make the tables of the
  new prep module.

## 1.1.2 - 2026-11-26

### Added

- **Company research**: on a job's page, the AI Assistant finds out about the company on the web: its ratings and
  reviews, what the people who work there like and complain about, what it pays, its benefits, its news, how its
  interviews go, and what to look into before saying yes. For an agency's posting, it researches the company the
  agency hires for.
- **The company's logo, found by the AI Assistant**: click a job's logo, or its initials, for a job saved without one
  or with the wrong one. The same menu removes a wrong logo.
- **Edit a job's title, company, link and employment type** from its facts, like its location and salary, e.g. the
  company of a job saved from an agency's site. The employment type always shows, with the common ones to pick from.
- **Edit a job's description**, with bold, italics and lists, which text pasted from a posting keeps too. A posting's
  `•` lines show as a list.
- **Run it here with JobWarden in Docker**: Settings → AI Assistant shows the two commands that put Claude Code in
  JobWarden's container, from Anthropic, and sign it in, once; it stays on JobWarden's volume across updates. The
  image has `curl` for Anthropic's installer, not Claude Code itself.

### Changed

- **What's new** starts with what changed, in points like these, and its notes no longer scroll sideways: long
  commands and code wrap.
- **Remove password**, in Settings → Your profile, is a form of its own: pressing Enter there no longer changes the
  password instead.

### Fixed

- **Run it here** reaches JobWarden at the server's own port, also when Docker publishes it on another.
- **Proton Mail Bridge with JobWarden in Docker**: the Inbox connects to Bridge, or any mail server on your computer,
  from Docker Desktop, OrbStack or Podman. The Proton Mail (Bridge) choice fills in `host.docker.internal`, the
  computer as the container names it, and a server typed as 127.0.0.1 is tried there too. On Linux, run the container
  with `network_mode: host`.

### Upgrading

- Two database migrations (V11, V12) run as the new version starts: nothing to do.

## 1.1.1 - 2026-11-24

### Fixed

- The name field's example, on the CV page and in the setup guide, is John Doe rather than a real person's name.

## 1.1.0 - 2026-11-24

### Added

- The watchlist reads companies' job boards on SmartRecruiters, Workable, Recruitee and Personio too, besides
  Greenhouse, Lever and Ashby: paste a link to one of their jobs or their careers page, or click the eye in the browser
  extension's popup there. JobWarden reads the public feeds these systems make for companies' careers sites, with no
  key and no AI, like the others. A database migration (V10) lets the new systems into the watched companies' table.
- [JobWarden in under 3 minutes](https://youtu.be/WS9_VcoEQZU), a video of what it does, in the README and on the
  wiki's home page; the file itself is `docs/video/jobwarden-video.mp4`.
- The wiki's [Installing Docker](https://github.com/CRV96/jobwarden/wiki/Installing-Docker): Docker on a Mac, Windows,
  Linux, a Raspberry Pi or a NAS, and what to do when it doesn't start.
- The wiki's browser extension page says how it keeps you from the same job twice: ★ or ✓ on its icon, and the job's
  status in its popup, on a posting you've saved.
- The browser extension is on the [Chrome Web Store](https://chromewebstore.google.com/detail/bjklifdmffkhiffbicofeohgdcpmobek)
  and [Firefox Add-ons](https://addons.mozilla.org/firefox/addon/jobwarden/): their badges are in the README and the
  wiki, and Settings → Browser extension has **Add to Chrome** and **Add to Firefox**.
- A setup guide: what to set up for each part of JobWarden to work (the CV, your name and contact details, the AI
  assistant, the browser extension, the mailbox, the watchlist), what each turns on, and which are done; the name and
  contact details are filled in right in it. It opens on its own while a step is left, until you say not to show it
  again; **Set up JobWarden** in the profile menu brings it back while a step is left.
- A CV the AI Assistant tailored to a job can be changed by hand: **Edit**, on its card and on the CV page, opens it in
  the CV page's fields, beside its preview.
- The jobs' count in the sidebar, and the Jobs page, follow what the browser extension saves from another tab, without
  reloading the page.
- **What's new**: every release, with what it changed (from its notes on GitHub), and which one runs; in the profile
  menu, and where the sidebar says a newer version is out. After an update, the first page each profile opens shows
  what changed since the version it saw before, once.
- The inbox's emails can be ticked, all at once too, and applied or dismissed together: each goes to the job and with
  the status its card shows; one with no job picked stays, and the page says so.
- Connecting a mailbox, or **Check now**, says so in a message in the page's corner, reads the emails in the background
  while the card shows it, and lists what it found when it's done, without reloading the page.

### Changed

- Jobs and Pipeline are one page: **Jobs**, as a **List** or a **Board**, switched next to its title; the sidebar opens
  the view you used last. The old `/pipeline` leads to the board.
- The statistics are on the homepage, below the rest, in two columns of cards each as tall as it needs; the Statistics
  page is gone, and `/statistics` leads there.
- Settings' two columns end level: About is under the AI assistant now.
- The Search Builder lists the remote job boards right after LinkedIn, and shows each platform as its name and its
  Copy and Open search buttons; **Show the queries** shows their text too, as your browser remembers.
- A job's side panel keeps **Open posting**, **Archive** and **Delete** at its foot, however far it's scrolled.
- Who's hiring: **Where** is picked from a list (anywhere, remote, or a country) rather than typed.

- Installing downloads `compose.yaml` with one command:
  `curl -L -o compose.yaml https://github.com/CRV96/jobwarden/releases/latest/download/compose.yaml` (`curl.exe` in
  Windows PowerShell).

### Fixed

- A CV tailored to a job shows your name and contact details from the CV page, those tailored before too: without a
  name on the CV page, it started with the job's title. When the CV page has no name or email, the job's CV card asks
  for them first.
- The inbox leaves newsletters and ads alone, such as a bank's offer: an email sent to many at once (its
  `List-Unsubscribe`, `List-Id` or `Precedence: bulk` header, or an unsubscribe link) counts only for a job it names, in
  so many words; "we'd like to offer you" is no longer an offer on its own; and in Romanian, the app (aplicația) is no
  longer read as an application.
- Connecting a mailbox no longer waits for the whole first reading before saying anything, which looked like nothing
  happened until the page was reloaded.

## 1.0.1 - 2026-11-18

### Fixed

- The Docker image runs on every platform Java 25 does: Intel and AMD (amd64); Apple Silicon Macs, ARM laptops,
  Raspberry Pi 4 and 5 on a 64-bit system, ARM NAS and cloud servers (arm64); and IBM's ppc64le and s390x. 1.0.0's was
  for amd64 alone, and Docker on an ARM computer refused it: "no matching manifest for linux/arm64/v8". 32-bit ARM
  can't be one: Java 25 isn't built for it.

## 1.0.0 - 2026-11-18

The first release.

### Added

- Health checks at `/actuator/health`, with `/liveness` and `/readiness`; the version, commit and Java at
  `/actuator/info`; metrics at `/actuator/metrics`, scheduled checks included (`tasks.scheduled.execution`). Nothing
  else of Actuator is exposed.
- A request id in every log line and in the `X-Request-Id` response header, and one for each run of a scheduled check.
  JSON logs with `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs`.
- The Docker image checks its own health (`HEALTHCHECK`), sizes its heap to the container's memory, and stops on running
  out of it. In Docker, change the port with `SERVER_PORT`, which the health check reads.
- The jar lists every library it carries (CycloneDX SBOM), for vulnerability scanners.
- The [wiki](https://github.com/CRV96/jobwarden/wiki): installing, getting started, updating, the settings, health
  checks and logs, troubleshooting, every page of the app, and how it's built. Its pages are `docs/wiki/`, published
  to the wiki on every push to `main`; the README keeps to what JobWarden is and how to start it.
- A "Skip to the page" link, the first stop of the Tab key on every page, past the sidebar's links.
- A password for a profile, in Settings → Your profile: choosing the profile asks for it, on the Profiles page or from
  the menu. Not a sign-in: the browser extension and the assistants don't need it.
- Log out, in the profile menu: leaves the profile in this browser and goes back to the Profiles page.
- The browser extension's popup can hide the notice of a newer JobWarden, until the next version.
- Each release has a `compose.yaml` that runs its Docker image with PostgreSQL, and notes on upgrading with the data
  kept: it lives in Docker volumes, so `docker compose pull && docker compose up -d` only replaces the server.
- The database's password, in Settings → Database: changed with the current one, it's given to PostgreSQL (its SCRAM
  hash only), JobWarden connects with it at once, and `~/.jobwarden/database.password` keeps it, encrypted with the
  secret key, for the next start, where it takes the place of the configured one (`SPRING_DATASOURCE_PASSWORD`, or the
  Compose files' `jobwarden`). Settings says when it's still that default. When the database refuses the kept one, say
  after restoring an older backup, the server starts with the configured one, and its log says so.
- A privacy policy, [PRIVACY.md](PRIVACY.md): what the server and the extension send, and where.
- Suggest a feature, from the profile menu, each page's How it works and Settings → About: it opens a new idea in
  JobWarden's GitHub discussions with the feature request's questions and the version in it, and the ideas so far to
  vote for.

### Changed

- The browser extension needs Firefox 140 or later, and declares what it sends to your server (the postings you save,
  the addresses it looks up), which Firefox asks you to accept as it's installed. Ready for Firefox Add-ons and the
  Chrome Web Store.
- The server listens on port **9273** ("WARD" on a phone's keypad) instead of 8080, which other tools often take.
  **Upgrading:** open http://localhost:9273; in the browser extension's settings, change the server's address; and
  connect your assistant again with the command Settings → AI Assistant shows (its old address has 8080). With Docker,
  take the new `compose.yaml`. `SERVER_PORT=8080` keeps the old port.
- A slim README; what it said is in the wiki, which replaces `docs/operations.md` too.
- The database's 49 migrations are 9, one per module (V1 to V9), which build the very same schema. **Upgrading:** a
  database the 49 built gets its migration history replaced by a baseline at V9 as the server starts, once; its tables
  and rows stay as they are. One the 49 built only in part stops the start: run the version before first.
- Every page runs under a Content Security Policy, with the browser's other defences on: no inline scripts, no framing
  by other sites, no referrer sent to the job boards the pages link to.
- A setting that's wrong (`JOBWARDEN_SECRET_KEY` that isn't a key, a duration that isn't one, an update repository that
  isn't `owner/name`) stops the server as it starts, with a message naming it, instead of failing later.
- Stopping the server lets the requests under way finish first, for up to 20 seconds.
- The server asks GitHub for a newer release every day on its own (`JOBWARDEN_UPDATES_EVERY`), not only when a page
  was opened six hours after the last check.
- Who's hiring: the roles and places to look for are limited to 500 characters each.

### Fixed

- Ashby boards: a hybrid job was saved as remote, and the countries of a job's other locations were left out.
- Watched boards: a posting dated without a time zone had no date at all, so it passed a search for recent postings
  however old it was.
- Lever boards: salaries with cents lost them (23.75–28.50 came out as 23–28).
- The MCP server answered a tool call without its required status or result with an internal error rather than saying
  what was missing.
- The home page: in Safari and Firefox, "The last 30 days" showed the charts' hidden text over their labels.
- After an upgrade, the pages could keep running the previous version's scripts and styles from the browser's cache.
  They're now checked with the server on every load (an unchanged one costs a "not modified").
- The jobs list: ticking a row's box opened it in the side panel (since the Content Security Policy above, before any
  release).

### Security

- The server answers only to the host names it knows as its own, which stops a web page from reaching it through a
  domain pointed at your computer (DNS rebinding). Reaching it by another name, e.g. through a reverse proxy, needs
  that name in `JOBWARDEN_ALLOWED_HOSTS`; IP addresses, `localhost` and LAN names work as before.
- A Lever board's salary written with a huge exponent (`1E+1000000000`) could tie the server up writing out a number of
  a billion digits; such amounts are now left out.
